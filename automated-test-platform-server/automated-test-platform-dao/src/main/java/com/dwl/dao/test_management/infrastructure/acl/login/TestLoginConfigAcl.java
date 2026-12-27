package com.dwl.dao.test_management.infrastructure.acl.login;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.EnableStatus;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.system.mapper.dict.DictDataMapper;
import com.dwl.model.domain.system.entity.DictData;
import com.dwl.model.domain.test_management.port.login.TestLoginConfig;
import com.dwl.model.domain.test_management.port.login.TestLoginConfigPort;
import com.dwl.model.domain.test_management.port.login.TestUserAccount;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.*;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.DICT_TYPE_TEST_LOGIN_CONFIG;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.DICT_TYPE_TEST_USER;

/**
 * 目标系统登录配置 ACL
 * <p>
 * 实现测试管理域的 TestLoginConfigPort：从系统域字典 sys_dict_data 读取
 * test_login_config 与 test_user 的 JSON 配置；平台仅运行在测试环境，
 * 允许字典中明文保存测试账号密码。配置缺失或格式不合法时返回空并记录告警，
 * 由调用方决定跳过登录步骤或按缺少登录配置报错。
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class TestLoginConfigAcl implements TestLoginConfigPort {

    /** 协作依赖：{@link DictDataMapper} */
    private final DictDataMapper dictDataMapper;
    /** 协作依赖：{@link ObjectMapper} */
    private final ObjectMapper objectMapper;

    /**
     * 读取当前生效的登录配置
     *
     * @return 登录配置，字典未配置或配置不合法时返回空
     */
    @Override
    public Optional<TestLoginConfig> load() {
        Optional<JsonNode> configNode = loadConfigNode();
        if (configNode.isEmpty()) {
            return Optional.empty();
        }
        JsonNode node = configNode.get();
        Optional<TestUserAccount> account = loadAccount();
        if (account.isEmpty()) {
            log.warn("登录配置不可用：缺少启用的测试账号字典项，dictType={}", DICT_TYPE_TEST_USER);
            return Optional.empty();
        }
        Map<String, String> requestFields = readRequestFields(node.get("requestFields"));
        String loginPath = text(node, "loginPath");
        String tokenJsonPath = text(node, "tokenJsonPath");
        String storageKey = text(node, "frontendTokenStorageKey");
        if (Objects.isNull(loginPath) || Objects.isNull(tokenJsonPath)
                || Objects.isNull(storageKey) || requestFields.isEmpty()) {
            log.warn("登录配置不完整：需要 loginPath/requestFields/tokenJsonPath/frontendTokenStorageKey，"
                    + "dictType={}", DICT_TYPE_TEST_LOGIN_CONFIG);
            return Optional.empty();
        }
        return Optional.of(new TestLoginConfig(
                loginPath,
                firstNonBlank(text(node, "method"), "POST"),
                firstNonBlank(text(node, "contentType"), "application/json"),
                requestFields,
                firstNonBlank(text(node, "tokenHeader"), "Authorization"),
                Objects.requireNonNullElse(text(node, "tokenPrefix"), ""),
                tokenJsonPath,
                storageKey,
                account.get()));
    }

    /**
     * 读取登录配置字典项的 JSON 根节点
     *
     * @return 配置节点，缺失或解析失败返回空
     */
    private Optional<JsonNode> loadConfigNode() {
        List<DictData> rows = dictDataMapper.selectList(new LambdaQueryWrapper<DictData>()
                .eq(DictData::getDictType, DICT_TYPE_TEST_LOGIN_CONFIG)
                .eq(DictData::getStatus, EnableStatus.ENABLED.getValue())
                .orderByAsc(DictData::getSortOrder)
                .orderByAsc(DictData::getId)
                .last("LIMIT 1"));
        if (rows.isEmpty()) {
            log.warn("登录配置缺失：字典类型 {} 没有启用的配置项", DICT_TYPE_TEST_LOGIN_CONFIG);
            return Optional.empty();
        }
        try {
            JsonNode node = objectMapper.readTree(rows.getFirst().getDictValue());
            if (Objects.isNull(node) || !node.isObject()) {
                log.warn("登录配置格式不合法：字典值必须是 JSON 对象，dictType={}",
                        DICT_TYPE_TEST_LOGIN_CONFIG);
                return Optional.empty();
            }
            return Optional.of(node);
        } catch (RuntimeException exception) {
            log.warn("登录配置解析失败：dictType={}，原因={}", DICT_TYPE_TEST_LOGIN_CONFIG,
                    exception.getMessage());
            return Optional.empty();
        }
    }

    /**
     * 读取首个可用的测试账号字典项
     *
     * @return 测试账号，缺失或解析失败返回空
     */
    private Optional<TestUserAccount> loadAccount() {
        List<DictData> rows = dictDataMapper.selectList(new LambdaQueryWrapper<DictData>()
                .eq(DictData::getDictType, DICT_TYPE_TEST_USER)
                .eq(DictData::getStatus, EnableStatus.ENABLED.getValue())
                .orderByAsc(DictData::getSortOrder)
                .orderByAsc(DictData::getId));
        for (DictData row : rows) {
            try {
                JsonNode node = objectMapper.readTree(row.getDictValue());
                if (Objects.isNull(node) || !node.isObject()) {
                    continue;
                }
                String username = text(node, "username");
                String password = text(node, "password");
                if (StringUtils.isNotNull(username) && StringUtils.isNotNull(password)) {
                    return Optional.of(new TestUserAccount(username, password,
                            text(node, "role"), text(node, "displayName")));
                }
            } catch (RuntimeException exception) {
                log.warn("测试账号字典项解析失败：id={}，原因={}", row.getId(),
                        exception.getMessage());
            }
        }
        return Optional.empty();
    }

    /**
     * 读取请求字段模板
     *
     * @param node requestFields 节点
     * @return 字段名到模板值的映射
     */
    private Map<String, String> readRequestFields(JsonNode node) {
        Map<String, String> fields = new LinkedHashMap<>();
        if (Objects.isNull(node) || !node.isObject()) {
            return fields;
        }
        node.properties().forEach(entry -> {
            JsonNode value = entry.getValue();
            if (Objects.isNull(value) || !value.isValueNode() || value.isNull()) {
                return;
            }
            fields.put(entry.getKey(), value.asString(""));
        });
        return fields;
    }

    /**
     * 读取 JSON 对象的字符串字段
     *
     * @param node  JSON 对象
     * @param field 字段名
     * @return 去空格文本，缺失或空白返回 null
     */
    private String text(JsonNode node, String field) {
        if (Objects.isNull(node) || !node.hasNonNull(field)) {
            return null;
        }
        JsonNode value = node.get(field);
        if (!value.isValueNode() || value.isNull()) {
            return null;
        }
        String text = value.asString("").trim();
        return text.isEmpty() ? null : text;
    }

    /**
     * 取首个非空白文本
     *
     * @param value    候选值
     * @param fallback 兜底值
     * @return 非空白结果
     */
    private String firstNonBlank(String value, String fallback) {
        return StringUtils.isNotNull(value) ? value : fallback;
    }
}
