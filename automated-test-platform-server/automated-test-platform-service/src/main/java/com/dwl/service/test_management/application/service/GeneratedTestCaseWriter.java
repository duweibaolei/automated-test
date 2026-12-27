package com.dwl.service.test_management.application.service;

import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.testmanagement.CasePriority;
import com.dwl.common.transaction.IndependentTransactionExecutor;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.port.login.TestLoginConfigPort;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.model.domain.test_management.service.CaseNoDomainService;
import com.dwl.service.test_management.application.assembler.TestCaseVoAssembler;
import com.dwl.service.test_management.application.dto.CaseScopeDTO;
import com.dwl.service.test_management.application.dto.GeneratedCaseWriteResult;
import com.dwl.service.test_management.application.port.dto.AiGeneratedCaseDraft;
import com.dwl.service.test_management.application.service.testcase.generation.GeneratedCaseElementBinder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.util.*;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.GENERATION_SOURCES;

/**
 * 生成用例落库器
 * <p>
 * 逐条在独立事务中完成编号、聚合根创建与步骤落库：单条唯一键冲突只回滚该条并按跳过处理，
 * 已落库的条目不受影响，保持「部分成功」语义；AI 调用发生在本方法之前，不占用数据库事务
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GeneratedTestCaseWriter {

    /** 协作依赖：{@link TestCaseRepository} */
    private final TestCaseRepository testCaseRepository;
    /** 协作依赖：{@link IndependentTransactionExecutor} */
    private final IndependentTransactionExecutor independentTransactionExecutor;
    /** 协作依赖：{@link TestLoginConfigPort} */
    private final TestLoginConfigPort testLoginConfigPort;
    /** 协作依赖：{@link GeneratedCaseElementBinder} */
    private final GeneratedCaseElementBinder generatedCaseElementBinder;

    /**
     * 落库生成用例
     *
     * @param moduleName       归属模块
     * @param scopes           技术覆盖范围
     * @param description      用例描述
     * @param createdBy        创建人
     * @param generationSource AI 生成来源，llm 或 heuristic
     * @param drafts           用例草稿
     * @return 落库结果
     */
    public GeneratedCaseWriteResult write(String moduleName, List<CaseScopeDTO> scopes,
                                          String description, Long createdBy, String generationSource,
                                          List<AiGeneratedCaseDraft> drafts) {
        String normalizedSource = normalizeGenerationSource(generationSource);
        List<String> names = drafts.stream().map(AiGeneratedCaseDraft::getName).toList();
        List<TestCase> existingCases = testCaseRepository.findByModuleAndNames(moduleName, names);
        Map<String, TestCase> existingByName = new LinkedHashMap<>();
        for (TestCase existing : existingCases) {
            existingByName.putIfAbsent(existing.getCaseName(), existing);
        }
        Set<String> takenNames = new HashSet<>(existingByName.keySet());
        List<TestCase> created = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        List<String> suggestions = new ArrayList<>();
        boolean loginEnabled = testLoginConfigPort.load().isPresent();

        for (AiGeneratedCaseDraft draft : drafts) {
            if (takenNames.contains(draft.getName())) {
                skipped.add(draft.getName());
                if (isHumanMaintained(existingByName.get(draft.getName()))) {
                    suggestions.add(draft.getName());
                }
                continue;
            }
            Map<Integer, Long> elementIds = generatedCaseElementBinder.bindElements(
                    moduleName, draft.getSteps());
            TestCase testCase;
            try {
                testCase = independentTransactionExecutor.execute(() -> persistOne(
                        moduleName, scopes, description, createdBy, normalizedSource, draft,
                        loginEnabled, elementIds));
            } catch (DuplicateKeyException exception) {
                // 并发确认时唯一键兜底：另一个事务已写入同名活动用例，只回滚本条并按跳过处理
                log.info("生成的用例因唯一键冲突已跳过：module={}，name={}", moduleName, draft.getName());
                skipped.add(draft.getName());
                continue;
            }
            takenNames.add(draft.getName());
            created.add(testCase);
        }
        log.info("生成的用例已保存：module={}，created={}，skipped={}，suggestions={}",
                moduleName, created.size(), skipped.size(), suggestions.size());
        return new GeneratedCaseWriteResult(created, skipped, suggestions);
    }

    /**
     * 在独立事务中落库单条生成用例
     *
     * @param moduleName       归属模块
     * @param scopes           技术覆盖范围
     * @param description      用例描述
     * @param createdBy        创建人
     * @param generationSource 归一化后的 AI 生成来源
     * @param draft            用例草稿
     * @param loginEnabled     是否前置登录步骤
     * @param elementIds       草稿步骤下标到自动沉淀页面元素 ID 的映射
     * @return 落库后的用例
     */
    private TestCase persistOne(String moduleName, List<CaseScopeDTO> scopes, String description,
                                Long createdBy, String generationSource, AiGeneratedCaseDraft draft,
                                boolean loginEnabled, Map<Integer, Long> elementIds) {
        TestCase testCase = TestCase.create(
                CaseNoDomainService.nextCaseNo(testCaseRepository.findMaxCaseNoNumber()), draft.getName(),
                moduleName, SourceType.AUTO.getCode(), CasePriority.P2.getCode(),
                description, null, null, createdBy);
        testCase.setGenerationSource(generationSource);
        testCase.replaceScopeRelations(TestCaseVoAssembler.toScopeRelations(testCase.getId(), scopes));
        // 字典配置了目标系统登录信息时，前置登录步骤由执行节点按字典配置获取令牌
        CaseStepDraftAssembler.append(testCase, draft.getSteps(), draft.getAssertions(),
                loginEnabled, elementIds);
        testCaseRepository.save(testCase);
        return testCase;
    }

    /**
     * 归一化 AI 生成来源
     * <p>
     * 只接受 llm 与 heuristic，其余取值一律落空，避免脏值进入统计
     *
     * @param generationSource 原始来源
     * @return 可落库的来源
     */
    private String normalizeGenerationSource(String generationSource) {
        if (Objects.isNull(generationSource)) {
            return null;
        }
        String trimmed = generationSource.trim();
        return GENERATION_SOURCES.contains(trimmed) ? trimmed : null;
    }

    /**
     * 判断已有用例是否由人工参与维护
     *
     * @param existing 已有用例
     * @return 人工、混合或外部导入来源返回 true
     */
    private boolean isHumanMaintained(TestCase existing) {
        if (Objects.isNull(existing)) {
            return false;
        }
        return SourceType.isHumanMaintained(existing.getSource());
    }
}
