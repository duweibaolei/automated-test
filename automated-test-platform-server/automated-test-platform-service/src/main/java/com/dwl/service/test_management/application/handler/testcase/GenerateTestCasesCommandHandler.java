package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.testmanagement.CaseConflictType;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.test_management.application.command.testcase.generate.GenerateTestCasesCommand;
import com.dwl.service.test_management.application.command.testcase.generate.GeneratedTestCaseCommand;
import com.dwl.service.test_management.application.dto.GeneratedCaseWriteResult;
import com.dwl.service.test_management.application.port.AiCaseGenerationPort;
import com.dwl.service.test_management.application.port.dto.AiCaseGenerationRequest;
import com.dwl.service.test_management.application.port.dto.AiCaseGenerationResult;
import com.dwl.service.test_management.application.port.dto.AiGeneratedCaseDraft;
import com.dwl.service.test_management.application.port.dto.AiGeneratedStep;
import com.dwl.service.test_management.application.service.GeneratedTestCaseWriter;
import com.dwl.service.test_management.application.vo.testcase.generation.GeneratedStepVO;
import com.dwl.service.test_management.application.vo.testcase.generation.GeneratedTestCaseVO;
import com.dwl.service.test_management.application.vo.testcase.generation.TestCaseGenerationVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * AI 用例生成命令处理器
 * <p>
 * 手工触发的独立命令，不在变更分析主链路内。预览调用 AI 并返回草稿与同名标记；
 * 确认只落库预览草稿，不重复调用 AI。AI 不可达或返回体非法时抛出明确业务错误，
 * 不落库、不伪造用例
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        AI 用例生成命令处理器
        
        手工触发的独立命令，不在变更分析主链路内。预览调用 AI 并返回草稿与同名标记；确认只落库预览草稿，不重复调用 AI。AI 不可达或返回体非法时抛出明确业务错误，不落库、不伪造用例
        """)
public class GenerateTestCasesCommandHandler {

    /**
     * 默认生成数量
     *
     */
    private static final int DEFAULT_MAX_CASES = 5;

    /**
     * 生成数量硬上限
     *
     */
    private static final int HARD_MAX_CASES = 10;

    private final AiCaseGenerationPort aiCaseGenerationPort;
    private final TestCaseRepository testCaseRepository;
    private final GeneratedTestCaseWriter generatedTestCaseWriter;

    /**
     * 处理 AI 用例生成命令
     *
     * @param command 生成命令
     * @return 预览或落库结果
     */
    public TestCaseGenerationVO handle(GenerateTestCasesCommand command) {
        int limit = resolveLimit(command.getMaxCases());
        if (Boolean.TRUE.equals(command.getPreview())) {
            return preview(command, limit);
        }
        return persist(command, limit);
    }

    /**
     * 预览生成结果
     *
     * @param command 生成命令
     * @param limit   数量上限
     * @return 预览结果
     */
    private TestCaseGenerationVO preview(GenerateTestCasesCommand command, int limit) {
        AiCaseGenerationResult result = requestDrafts(command);

        List<AiGeneratedCaseDraft> drafts = result.getTestCases().stream().limit(limit).toList();
        List<String> names = drafts.stream().map(AiGeneratedCaseDraft::getName).toList();
        List<TestCase> existingCases = testCaseRepository.findByModuleAndNames(command.getModuleName(), names);
        Map<String, TestCase> existingByName = new HashMap<>();
        for (TestCase existing : existingCases) {
            existingByName.putIfAbsent(existing.getCaseName(), existing);
        }
        List<GeneratedTestCaseVO> cases = new ArrayList<>(drafts.size());
        List<String> skipped = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (AiGeneratedCaseDraft draft : drafts) {
            TestCase existing = existingByName.get(draft.getName());
            boolean batchDuplicate = !seen.add(draft.getName());
            boolean duplicate = Objects.nonNull(existing) || batchDuplicate;
            if (duplicate) {
                skipped.add(draft.getName());
            }
            cases.add(toPreviewVO(draft, duplicate, resolveConflictType(existing), existing));
        }
        TestCaseGenerationVO vo = new TestCaseGenerationVO();
        vo.setPreview(true);
        vo.setSource(result.getSource());
        vo.setLlmStatus(result.getLlmStatus());
        vo.setTestCases(cases);
        vo.setSkipped(skipped);
        vo.setSuggestions(cases.stream()
                .filter(caseVO -> caseVO.getConflictType() == CaseConflictType.SUGGEST_UPDATE)
                .map(GeneratedTestCaseVO::getName)
                .toList());
        log.info("AI 用例生成预览：module={}，cases={}，duplicates={}，suggestions={}",
                command.getModuleName(), cases.size(), skipped.size(), vo.getSuggestions().size());
        return vo;
    }

    /**
     * 生成并直接落库
     * <p>
     * 供变更分析完成后的异步链路复用同一套 AI 调用与落库编排：AI 不可达或返回体非法时
     * 抛出业务异常且不落库；异步链路没有登录用户，创建人传 null
     *
     * @param command 生成命令
     * @return 落库结果
     */
    public TestCaseGenerationVO generateAndPersist(GenerateTestCasesCommand command) {
        int limit = resolveLimit(command.getMaxCases());
        AiCaseGenerationResult result = requestDrafts(command);
        List<AiGeneratedCaseDraft> drafts = Objects.isNull(result.getTestCases()) ? List.of()
                : result.getTestCases().stream()
                .limit(limit)
                .filter(draft -> Objects.nonNull(draft.getName()) && !draft.getName().isBlank())
                .toList();

        TestCaseGenerationVO vo = new TestCaseGenerationVO();
        vo.setPreview(false);
        if (drafts.isEmpty()) {
            vo.setTestCases(List.of());
            vo.setSkipped(List.of());
            log.info("跳过 AI 用例生成：没有生成草稿，module={}，page={}",
                    command.getModuleName(), command.getPageUrl());
            return vo;
        }

        String description = "AI 生成用例；页面：" + command.getPageUrl();
        GeneratedCaseWriteResult writeResult = generatedTestCaseWriter.write(
                command.getModuleName(), command.getScopes(), description, null, result.getSource(), drafts);
        vo.setTestCases(writeResult.getCreated().stream().map(this::toCreatedVO).toList());
        vo.setSkipped(writeResult.getSkipped());
        vo.setSuggestions(writeResult.getSuggestions());
        log.info("AI 生成的用例已保存：module={}，created={}，skipped={}",
                command.getModuleName(), writeResult.getCreated().size(), writeResult.getSkipped().size());
        return vo;
    }

    /**
     * 调用 AI 生成草稿
     *
     * @param command 生成命令
     * @return AI 生成结果
     */
    private AiCaseGenerationResult requestDrafts(GenerateTestCasesCommand command) {
        AiCaseGenerationResult result = aiCaseGenerationPort.generate(AiCaseGenerationRequest.builder()
                .pageUrl(command.getPageUrl())
                .pageDescription(command.getPageDescription())
                .requirement(command.getRequirement())
                .build());
        if (!result.isGenerated()) {
            throw new BusinessException(resolveFailureCode(result), result.getFailureReason());
        }
        return result;
    }

    /**
     * 确认落库预览草稿
     *
     * @param command 生成命令
     * @param limit   数量上限
     * @return 落库结果
     */
    private TestCaseGenerationVO persist(GenerateTestCasesCommand command, int limit) {
        if (Objects.isNull(command.getTestCases()) || command.getTestCases().isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "缺少待落库用例");
        }
        List<AiGeneratedCaseDraft> drafts = command.getTestCases().stream()
                .limit(limit)
                .map(this::toDraft)
                .filter(draft -> Objects.nonNull(draft.getName()) && !draft.getName().isBlank())
                .toList();
        if (drafts.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "缺少待落库用例");
        }

        String description = "AI 生成用例；页面：" + command.getPageUrl();
        GeneratedCaseWriteResult writeResult = generatedTestCaseWriter.write(
                command.getModuleName(), command.getScopes(), description,
                SecurityUtil.getCurrentUserId(), command.getGenerationSource(), drafts);

        TestCaseGenerationVO vo = new TestCaseGenerationVO();
        vo.setPreview(false);
        vo.setTestCases(writeResult.getCreated().stream().map(this::toCreatedVO).toList());
        vo.setSkipped(writeResult.getSkipped());
        vo.setSuggestions(writeResult.getSuggestions());
        log.info("AI 用例已保存：module={}，created={}，skipped={}",
                command.getModuleName(), writeResult.getCreated().size(), writeResult.getSkipped().size());
        return vo;
    }

    /**
     * 解析生成数量上限
     *
     * @param maxCases 入参数量
     * @return 实际上限
     */
    private int resolveLimit(Integer maxCases) {
        int requested = Objects.isNull(maxCases) ? DEFAULT_MAX_CASES : maxCases;
        return Math.max(1, Math.min(requested, HARD_MAX_CASES));
    }

    /**
     * 解析失败错误码
     *
     * @param result AI 结果
     * @return 错误码
     */
    private ErrorCode resolveFailureCode(AiCaseGenerationResult result) {
        return Objects.isNull(result.getFailureCode()) ? ErrorCode.AI_SERVICE_UNAVAILABLE : result.getFailureCode();
    }

    /**
     * 转换预览视图
     *
     * @param draft     草稿
     * @param duplicate 是否重复
     * @return 预览视图
     */
    private GeneratedTestCaseVO toPreviewVO(AiGeneratedCaseDraft draft, boolean duplicate,
                                            CaseConflictType conflictType, TestCase existing) {
        return BeanCopyUtils.copy(draft, GeneratedTestCaseVO.class, (source, target) -> {
            target.setDuplicate(duplicate);
            target.setConflictType(conflictType);
            target.setSteps(toStepVOs(source.getSteps()));
            if (Objects.nonNull(existing)) {
                target.setExistingCaseId(Objects.toString(existing.getId(), null));
                target.setExistingSource(existing.getSource());
                target.setExistingVersion(existing.getVersion());
            }
        });
    }

    /**
     * 判定同名已有用例的冲突类型
     *
     * @param existing 已有用例，可为空
     * @return 冲突类型
     */
    private CaseConflictType resolveConflictType(TestCase existing) {
        if (Objects.isNull(existing)) {
            return CaseConflictType.NONE;
        }
        return CaseConflictType.fromExistingSource(existing.getSource());
    }

    /**
     * 转换落库视图
     *
     * @param testCase 已落库用例
     * @return 落库视图
     */
    private GeneratedTestCaseVO toCreatedVO(TestCase testCase) {
        return BeanCopyUtils.copy(testCase, GeneratedTestCaseVO.class, (source, target) -> {
            target.setId(Objects.toString(source.getId(), null));
            target.setName(source.getCaseName());
            target.setSteps(null);
        });
    }

    /**
     * 转换步骤视图
     *
     * @param steps AI 步骤
     * @return 步骤视图
     */
    private List<GeneratedStepVO> toStepVOs(List<AiGeneratedStep> steps) {
        if (Objects.isNull(steps) || steps.isEmpty()) {
            return List.of();
        }
        return BeanCopyUtils.copyList(steps, GeneratedStepVO.class);
    }

    /**
     * 转换确认入参为草稿
     *
     * @param input 用例入参
     * @return 草稿
     */
    private AiGeneratedCaseDraft toDraft(GeneratedTestCaseCommand input) {
        return BeanCopyUtils.copy(input, AiGeneratedCaseDraft.class, (source, target) -> {
            target.setSteps(BeanCopyUtils.copyList(source.getSteps(), AiGeneratedStep.class));
            target.setAssertions(Objects.isNull(source.getAssertions())
                    ? List.of() : source.getAssertions());
        });
    }
}