package com.dwl.service.test_management.application.service.testcase.generation;

import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.execution.ActionType;
import com.dwl.common.enums.testmanagement.LocatorType;
import com.dwl.common.util.StringUtils;
import com.dwl.common.util.digest.DigestUtils;
import com.dwl.model.domain.test_management.aggregate.PageElement;
import com.dwl.model.domain.test_management.repository.PageElementRepository;
import com.dwl.service.test_management.application.port.dto.AiGeneratedStep;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.AUTO_ELEMENT_CODE_PREFIX;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.AUTO_ELEMENT_DESCRIPTION_MAX_LENGTH;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.AUTO_ELEMENT_DESCRIPTION_PREFIX;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.AUTO_ELEMENT_FALLBACK_HASH_LENGTH;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.AUTO_ELEMENT_FALLBACK_TEST_ID_PREFIX;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.AUTO_ELEMENT_HASH_LENGTH;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.AUTO_ELEMENT_NAME_MAX_LENGTH;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.AUTO_ELEMENT_PAGE_NAME_MAX_LENGTH;
import static com.dwl.common.util.text.TextUtils.truncate;

/**
 * 生成用例页面元素自动沉淀器
 * <p>
 * 从 AI 生成步骤的 target 识别定位方式并幂等沉淀页面元素：支持 xpath/css/id/name/data-testid
 * 等显式前缀与常见选择器写法，无法识别为选择器的自然语言目标按 data-testid 兜底生成稳定编码；
 * 单个元素识别或写入失败只跳过该步骤，不中断用例落库
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GeneratedCaseElementBinder {

    /**
     * 需要关联页面元素的动作集合
     */
    private static final Set<ActionType> ELEMENT_ACTIONS = EnumSet.of(
            ActionType.CLICK, ActionType.DOUBLE_CLICK, ActionType.RIGHT_CLICK,
            ActionType.TYPE, ActionType.CLEAR, ActionType.SELECT_OPTION,
            ActionType.CHECK, ActionType.UNCHECK, ActionType.HOVER,
            ActionType.WAIT_FOR_ELEMENT, ActionType.UPLOAD_FILE,
            ActionType.DOWNLOAD_FILE, ActionType.DRAG_AND_DROP);

    /**
     * 显式定位前缀规则，注意长前缀在前避免被短前缀误匹配
     */
    private static final List<PrefixRule> PREFIX_RULES = List.of(
            new PrefixRule("partiallinktext=", LocatorType.PARTIAL_LINK_TEXT.getCode()),
            new PrefixRule("linktext=", LocatorType.LINK_TEXT.getCode()),
            new PrefixRule("data-testid=", LocatorType.DATA_TEST_ID.getCode()),
            new PrefixRule("testid=", LocatorType.DATA_TEST_ID.getCode()),
            new PrefixRule("classname=", LocatorType.CLASS_NAME.getCode()),
            new PrefixRule("tagname=", LocatorType.TAG_NAME.getCode()),
            new PrefixRule("xpath=", LocatorType.XPATH.getCode()),
            new PrefixRule("name=", LocatorType.NAME.getCode()),
            new PrefixRule("css=", LocatorType.CSS.getCode()),
            new PrefixRule("id=", LocatorType.ID.getCode()));

    /**
     * CSS 选择器形态判定：标签开头后接结构字符，或单个标签名
     */
    private static final Pattern CSS_HINT_PATTERN =
            Pattern.compile("^[a-zA-Z][a-zA-Z0-9_-]*(?:[.#\\[>+~:\\s][\\s\\S]*)?$");

    /**
     * 页面元素仓储
     */
    private final PageElementRepository pageElementRepository;

    /**
     * 为生成步骤批量沉淀并解析页面元素
     *
     * @param moduleName 用例归属模块，作为元素所属页面
     * @param steps      草稿步骤列表
     * @return 草稿步骤下标到页面元素 ID 的映射，无可用元素时返回空映射
     */
    public Map<Integer, Long> bindElements(String moduleName, List<AiGeneratedStep> steps) {
        if (Objects.isNull(steps) || steps.isEmpty()) {
            return Map.of();
        }
        String pageName = normalizePageName(moduleName);
        Map<Integer, Long> elementIds = new LinkedHashMap<>();
        for (int index = 0; index < steps.size(); index++) {
            AiGeneratedStep step = steps.get(index);
            if (!isElementAction(step)) {
                continue;
            }
            try {
                Long elementId = resolveElement(pageName, step.getTarget());
                if (Objects.nonNull(elementId)) {
                    elementIds.put(index, elementId);
                }
            } catch (RuntimeException exception) {
                log.warn("自动沉淀页面元素失败，已跳过该步骤：page={}，target={}，reason={}",
                        pageName, step.getTarget(), exception.getMessage(), exception);
            }
        }
        return elementIds;
    }

    /**
     * 判断步骤是否为需要元素的动作且目标非空
     *
     * @param step 草稿步骤
     * @return 需要沉淀元素返回 true
     */
    private boolean isElementAction(AiGeneratedStep step) {
        if (Objects.isNull(step) || !StringUtils.isNotNull(step.getTarget())) {
            return false;
        }
        String action = Objects.isNull(step.getAction()) ? "" : step.getAction().trim();
        ActionType mapped = ActionType.fromCode(action);
        return Objects.nonNull(mapped) && ELEMENT_ACTIONS.contains(mapped);
    }

    /**
     * 解析并幂等保存单个页面元素
     *
     * @param pageName 所属页面，可为空
     * @param rawTarget 步骤目标
     * @return 页面元素 ID，无法解析或写入冲突时返回 null
     */
    private Long resolveElement(String pageName, String rawTarget) {
        String target = rawTarget.trim();
        if (target.isEmpty()) {
            return null;
        }
        LocatorSpec spec = parseLocator(pageName, target);
        PageElement existing = pageElementRepository.findByLocator(
                pageName, spec.locatorType(), spec.locatorValue());
        if (Objects.nonNull(existing)) {
            return existing.getId();
        }
        String elementCode = buildElementCode(pageName, spec);
        String elementName = truncate(target, AUTO_ELEMENT_NAME_MAX_LENGTH);
        PageElement element = PageElement.create(elementCode, elementName, pageName,
                spec.locatorType(), spec.locatorValue(), SourceType.AUTO.getCode());
        element.updateInfo(elementName, pageName, null, null,
                truncate(AUTO_ELEMENT_DESCRIPTION_PREFIX + target, AUTO_ELEMENT_DESCRIPTION_MAX_LENGTH));
        try {
            pageElementRepository.save(element);
            log.info("自动沉淀页面元素：page={}，code={}，locatorType={}",
                    pageName, elementCode, spec.locatorType());
            return element.getId();
        } catch (DuplicateKeyException exception) {
            PageElement concurrent = pageElementRepository.findByLocator(
                    pageName, spec.locatorType(), spec.locatorValue());
            if (Objects.nonNull(concurrent)) {
                return concurrent.getId();
            }
            log.warn("自动沉淀页面元素唯一键冲突且未找到既有元素：page={}，code={}", pageName, elementCode);
            return null;
        }
    }

    /**
     * 解析定位方式
     *
     * @param pageName 所属页面，可为空
     * @param target   去除首尾空白的目标文本
     * @return 定位类型与定位值
     */
    private LocatorSpec parseLocator(String pageName, String target) {
        String lower = target.toLowerCase(Locale.ROOT);
        for (PrefixRule rule : PREFIX_RULES) {
            if (lower.startsWith(rule.prefix())) {
                String value = target.substring(rule.prefix().length()).trim();
                if (value.isEmpty()) {
                    return fallbackLocator(pageName, target);
                }
                return new LocatorSpec(rule.locatorType(), value);
            }
        }
        if (target.startsWith("//") || target.startsWith("/html")
                || target.startsWith("(//") || target.startsWith("(/")) {
            return new LocatorSpec(LocatorType.XPATH.getCode(), target);
        }
        if (target.startsWith("#") || target.startsWith(".") || target.startsWith("[")) {
            return new LocatorSpec(LocatorType.CSS.getCode(), target);
        }
        if (CSS_HINT_PATTERN.matcher(target).matches()) {
            return new LocatorSpec(LocatorType.CSS.getCode(), target);
        }
        return fallbackLocator(pageName, target);
    }

    /**
     * 构造自然语言目标的兜底定位符
     *
     * @param pageName 所属页面，可为空
     * @param target   原始目标
     * @return 兜底定位规格
     */
    private LocatorSpec fallbackLocator(String pageName, String target) {
        String hash = DigestUtils.sha256Hex(Objects.toString(pageName, "") + "|" + target);
        String testId = AUTO_ELEMENT_FALLBACK_TEST_ID_PREFIX
                + hash.substring(0, AUTO_ELEMENT_FALLBACK_HASH_LENGTH);
        return new LocatorSpec(LocatorType.DATA_TEST_ID.getCode(), testId);
    }

    /**
     * 生成稳定的自动元素编码
     *
     * @param pageName 所属页面，可为空
     * @param spec     定位规格
     * @return 元素编码
     */
    private String buildElementCode(String pageName, LocatorSpec spec) {
        String key = Objects.toString(pageName, "") + "|" + spec.locatorType() + "|" + spec.locatorValue();
        String hash = DigestUtils.sha256Hex(key);
        return AUTO_ELEMENT_CODE_PREFIX + hash.substring(0, AUTO_ELEMENT_HASH_LENGTH);
    }

    /**
     * 归一化所属页面名称
     *
     * @param moduleName 用例归属模块
     * @return 页面名称，空白时返回 null
     */
    private String normalizePageName(String moduleName) {
        if (!StringUtils.isNotNull(moduleName)) {
            return null;
        }
        String trimmed = moduleName.trim();
        return trimmed.isEmpty() ? null : truncate(trimmed, AUTO_ELEMENT_PAGE_NAME_MAX_LENGTH);
    }

    /**
     * 显式定位前缀规则
     *
     * @param prefix      前缀文本（小写）
     * @param locatorType 定位类型编码
     */
    private record PrefixRule(String prefix, String locatorType) {
    }

    /**
     * 定位规格
     *
     * @param locatorType  定位类型编码
     * @param locatorValue 定位值
     */
    private record LocatorSpec(String locatorType, String locatorValue) {
    }
}
