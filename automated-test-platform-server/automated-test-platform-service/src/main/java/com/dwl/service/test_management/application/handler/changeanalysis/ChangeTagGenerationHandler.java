package com.dwl.service.test_management.application.handler.changeanalysis;

import com.dwl.common.enums.code_analysis.RiskLevel;
import com.dwl.common.enums.testmanagement.tag.TagCategory;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.code_analysis.port.AffectedCaseSelectionPort;
import com.dwl.model.domain.code_analysis.port.auto.ChangeTagGenerationPort;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.port.AnalysisRiskQueryPort;
import com.dwl.model.domain.test_management.repository.CaseTagRepository;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.TAG_AI_GENERATED_COLOR;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.TAG_AI_GENERATED_NAME;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.TAG_CHANGE_REGRESSION_COLOR;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.TAG_CHANGE_REGRESSION_NAME;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.TAG_MODULE_COLOR;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.TAG_MODULE_PREFIX;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.TAG_NAME_MAX_LENGTH;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.TAG_RISK_HIGH_COLOR;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.TAG_RISK_HIGH_NAME;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.TAG_RISK_LOW_COLOR;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.TAG_RISK_LOW_NAME;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.TAG_RISK_MEDIUM_COLOR;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.TAG_RISK_MEDIUM_NAME;
import static com.dwl.common.util.text.TextUtils.truncate;

/**
 * 变更分析用例标签自动生成处理器
 * <p>
 * 实现模型层 ChangeTagGenerationPort：为分析圈选出的用例幂等构建并绑定标准标签，
 * 覆盖场景（变更回归）、风险（低/中/高风险）、来源（AI生成）与模块（模块-名称）四个维度
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChangeTagGenerationHandler implements ChangeTagGenerationPort {

    /** 协作依赖：{@link AffectedCaseSelectionPort} */
    private final AffectedCaseSelectionPort affectedCaseSelectionPort;
    /** 协作依赖：{@link TestCaseRepository} */
    private final TestCaseRepository testCaseRepository;
    /** 协作依赖：{@link CaseTagRepository} */
    private final CaseTagRepository caseTagRepository;
    /** 协作依赖：{@link AnalysisRiskQueryPort} */
    private final AnalysisRiskQueryPort analysisRiskQueryPort;

    /**
     * 按变更分析自动构建标签并绑定用例
     *
     * @param analysisId 分析 ID
     * @return 本次绑定的用例标签关系数量，没有可绑定用例时返回 0
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int generateForAnalysis(Long analysisId) {
        if (Objects.isNull(analysisId)) {
            log.warn("跳过自动标签：缺少 analysisId");
            return 0;
        }
        List<Long> selectedCaseIds = affectedCaseSelectionPort.findSelectedCaseIds(analysisId);
        if (Objects.isNull(selectedCaseIds) || selectedCaseIds.isEmpty()) {
            log.info("跳过自动标签：没有关联用例，analysisId={}", analysisId);
            return 0;
        }
        List<TestCase> cases = testCaseRepository.findByIds(selectedCaseIds);
        if (Objects.isNull(cases) || cases.isEmpty()) {
            log.info("跳过自动标签：关联用例均不存在，analysisId={}", analysisId);
            return 0;
        }

        int bound = bindTag(selectedCaseIds, TAG_CHANGE_REGRESSION_NAME,
                TAG_CHANGE_REGRESSION_COLOR, TagCategory.SCENE.getCode());
        TagSpec riskSpec = resolveRiskTag(analysisRiskQueryPort.findEffectiveRiskLevel(analysisId).orElse(null));
        if (Objects.nonNull(riskSpec)) {
            bound += bindTag(selectedCaseIds, riskSpec.name(), riskSpec.color(), TagCategory.RISK.getCode());
        }
        List<Long> aiCaseIds = cases.stream()
                .filter(testCase -> StringUtils.isNotNull(testCase.getGenerationSource()))
                .map(TestCase::getId)
                .toList();
        bound += bindTag(aiCaseIds, TAG_AI_GENERATED_NAME, TAG_AI_GENERATED_COLOR, TagCategory.SOURCE.getCode());
        Map<String, List<Long>> caseIdsByModule = cases.stream()
                .filter(testCase -> StringUtils.isNotNull(testCase.getModuleName()))
                .filter(testCase -> !testCase.getModuleName().trim().isEmpty())
                .collect(Collectors.groupingBy(testCase -> testCase.getModuleName().trim(),
                        LinkedHashMap::new,
                        Collectors.mapping(TestCase::getId, Collectors.toList())));
        for (Map.Entry<String, List<Long>> entry : caseIdsByModule.entrySet()) {
            String tagName = truncate(TAG_MODULE_PREFIX + entry.getKey(), TAG_NAME_MAX_LENGTH);
            bound += bindTag(entry.getValue(), tagName, TAG_MODULE_COLOR, TagCategory.MODULE.getCode());
        }
        log.info("自动标签绑定完成：analysisId={}，cases={}，bound={}", analysisId, cases.size(), bound);
        return bound;
    }

    /**
     * 确保标签存在并绑定到用例
     *
     * @param caseIds  用例 ID 列表
     * @param tagName  标签名称
     * @param tagColor 标签颜色
     * @param category 标签分类
     * @return 本次绑定的用例数量
     */
    private int bindTag(List<Long> caseIds, String tagName, String tagColor, String category) {
        if (Objects.isNull(caseIds) || caseIds.isEmpty()) {
            return 0;
        }
        Long tagId = ensureTag(tagName, tagColor, category);
        if (Objects.isNull(tagId)) {
            return 0;
        }
        int bound = 0;
        for (Long caseId : caseIds) {
            if (Objects.isNull(caseId)) {
                continue;
            }
            testCaseRepository.addTagRelations(caseId, List.of(tagId));
            bound++;
        }
        return bound;
    }

    /**
     * 按名称查找或创建标签
     *
     * @param tagName  标签名称
     * @param tagColor 标签颜色
     * @param category 标签分类
     * @return 标签 ID，创建冲突且未找到既有标签时返回 null
     */
    private Long ensureTag(String tagName, String tagColor, String category) {
        CaseTag existing = caseTagRepository.findByTagName(tagName);
        if (Objects.nonNull(existing)) {
            return existing.getId();
        }
        try {
            CaseTag caseTag = CaseTag.create(tagName, tagColor, category);
            caseTagRepository.save(caseTag);
            log.info("自动创建用例标签：tagName={}，category={}", tagName, category);
            return caseTag.getId();
        } catch (DuplicateKeyException exception) {
            CaseTag concurrent = caseTagRepository.findByTagName(tagName);
            if (Objects.nonNull(concurrent)) {
                return concurrent.getId();
            }
            log.warn("自动创建用例标签冲突且未找到既有标签：tagName={}", tagName);
            return null;
        }
    }

    /**
     * 解析风险等级对应的标签规格
     *
     * @param riskLevel 生效风险等级编码
     * @return 标签规格，未知风险等级返回 null
     */
    private TagSpec resolveRiskTag(String riskLevel) {
        RiskLevel level = RiskLevel.fromCode(riskLevel);
        if (Objects.isNull(level)) {
            return null;
        }
        return switch (level) {
            case HIGH -> new TagSpec(TAG_RISK_HIGH_NAME, TAG_RISK_HIGH_COLOR);
            case MEDIUM -> new TagSpec(TAG_RISK_MEDIUM_NAME, TAG_RISK_MEDIUM_COLOR);
            case LOW -> new TagSpec(TAG_RISK_LOW_NAME, TAG_RISK_LOW_COLOR);
        };
    }

    /**
     * 自动标签规格
     *
     * @param name  标签名称
     * @param color 标签颜色
     */
    private record TagSpec(String name, String color) {
    }
}
