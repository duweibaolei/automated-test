package com.dwl.service.test_management.application.handler.testcase.command.generation;

import com.dwl.common.enums.testmanagement.ScopeType;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.code_analysis.port.AffectedCaseSelectionPort;
import com.dwl.model.domain.code_analysis.port.ChangeCaseGenerationPort;
import com.dwl.model.domain.code_analysis.port.ChangeCaseGenerationStatePort;
import com.dwl.model.domain.code_analysis.port.ChangeCaseTarget;
import com.dwl.model.domain.code_analysis.port.ChangeCaseTargetQueryPort;
import com.dwl.service.test_management.application.command.testcase.generate.GenerateTestCasesCommand;
import com.dwl.service.test_management.application.dto.CaseScopeDTO;
import com.dwl.service.test_management.application.port.CaseGenerationAlertPort;
import com.dwl.service.test_management.application.vo.testcase.generation.GeneratedTestCaseVO;
import com.dwl.service.test_management.application.vo.testcase.generation.TestCaseGenerationVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.CHANGE_CASE_MAX_CASES_PER_TARGET;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.CHANGE_CASE_MAX_TARGETS_PER_ANALYSIS;

/**
 * 变更分析自动生成用例处理器
 * <p>
 * 实现模型层 ChangeCaseGenerationPort: 按分析 ID 解析页面目标，复用
 * GenerateTestCasesCommandHandler 的生成与落库编排；单次分析最多 5 个页面，
 * 每个页面最多 5 条用例；单个页面失败记录原因并继续，全部页面失败标记 failed
 * 并触发异常告警，部分失败标记 generated 并记录告警摘要，不影响事件确认
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChangeCaseGenerationHandler implements ChangeCaseGenerationPort {

    /** 协作依赖：{@link ChangeCaseTargetQueryPort} */
    private final ChangeCaseTargetQueryPort changeCaseTargetQueryPort;
    /** 协作依赖：{@link ChangeCaseGenerationStatePort} */
    private final ChangeCaseGenerationStatePort changeCaseGenerationStatePort;
    /** 协作依赖：{@link GenerateTestCasesCommandHandler} */
    private final GenerateTestCasesCommandHandler generateTestCasesCommandHandler;
    /** 协作依赖：{@link CaseGenerationAlertPort} */
    private final CaseGenerationAlertPort caseGenerationAlertPort;
    /** 协作依赖：{@link AffectedCaseSelectionPort} */
    private final AffectedCaseSelectionPort affectedCaseSelectionPort;

    /**
     * 按分析结果自动生成用例并落库
     * <p>
     * 生成前先抢占分析级状态，只有把 pending 抢占为 generating 的消费者继续生成，
     * 重复投递或并发消费直接跳过；无页面目标标记 skipped，正常或部分失败结束标记 generated，
     * 全部页面失败或异常中断标记 failed 并触发告警，同时吞掉异常不影响事件确认
     *
     * @param analysisId 分析 ID
     * @return 本次实际创建的用例数量
     */
    @Override
    public int generateForAnalysis(Long analysisId) {
        if (Objects.isNull(analysisId)) {
            log.warn("跳过自动生成用例：缺少 analysisId");
            return 0;
        }
        try {
            if (!changeCaseGenerationStatePort.claim(analysisId)) {
                log.info("跳过自动生成用例：生成任务已被领取，analysisId={}", analysisId);
                return 0;
            }
            return doGenerate(analysisId);
        } catch (RuntimeException exception) {
            // 意外失败标记 failed 并告警，避免消费端因生成失败丢弃事件
            String reason = "自动生成用例异常：" + resolveMessage(exception);
            log.error("自动生成用例失败：analysisId={}", analysisId, exception);
            markFailedAndAlert(analysisId, reason);
            return 0;
        }
    }

    /**
     * 执行生成并回写终态
     *
     * @param analysisId 分析 ID
     * @return 本次实际创建的用例数量
     */
    private int doGenerate(Long analysisId) {
        List<ChangeCaseTarget> targets = changeCaseTargetQueryPort.resolveTargets(analysisId);
        if (Objects.isNull(targets) || targets.isEmpty()) {
            log.info("跳过自动生成用例：没有页面目标，analysisId={}", analysisId);
            changeCaseGenerationStatePort.markSkipped(analysisId);
            return 0;
        }

        int created = 0;
        int processed = 0;
        Set<Long> createdCaseIds = new LinkedHashSet<>();
        List<String> failures = new ArrayList<>();
        for (ChangeCaseTarget target : targets) {
            if (processed >= CHANGE_CASE_MAX_TARGETS_PER_ANALYSIS) {
                break;
            }
            processed++;
            try {
                TestCaseGenerationVO result =
                        generateTestCasesCommandHandler.generateAndPersist(toCommand(target));
                List<GeneratedTestCaseVO> testCases = result.getTestCases();
                created += Objects.isNull(testCases) ? 0 : testCases.size();
                collectCreatedCaseIds(testCases, createdCaseIds);
            } catch (Exception e) {
                recordPageFailure(analysisId, target, e, failures);
            }
        }
        linkGeneratedCases(analysisId, createdCaseIds);
        if (failures.size() == processed) {
            String reason = "全部页面生成失败（" + failures.size() + "/" + processed + "）："
                    + String.join("；", failures);
            log.error("自动生成用例失败：analysisId={}，targets={}，processed={}，reason={}",
                    analysisId, targets.size(), processed, reason);
            markFailedAndAlert(analysisId, reason);
            return created;
        }
        if (!failures.isEmpty()) {
            String warning = "部分页面生成失败（" + failures.size() + "/" + processed + "）："
                    + String.join("；", failures);
            changeCaseGenerationStatePort.markGenerated(analysisId, warning);
            notifyAlert(analysisId, warning);
            log.warn("自动生成用例部分完成：analysisId={}，{}", analysisId, warning);
            return created;
        }
        changeCaseGenerationStatePort.markGenerated(analysisId, null);
        log.info("自动生成用例完成：analysisId={}，targets={}，processed={}，created={}",
                analysisId, targets.size(), processed, created);
        return created;
    }

    /**
     * 记录单个页面自动生成用例的失败原因，不中断其他页面生成
     *
     * @param analysisId 分析 ID
     * @param target     页面目标
     * @param exception  异常
     * @param failures   失败原因集合
     */
    private void recordPageFailure(Long analysisId, ChangeCaseTarget target, Exception exception,
                                   List<String> failures) {
        // 单个页面失败记录原因并继续，全部失败时由终态回写统一告警
        String failure = target.pageUrl() + "：" + resolveMessage(exception);
        failures.add(failure);
        log.warn("按页面自动生成用例失败，继续执行：analysisId={}，page={}，reason={}",
                analysisId, target.pageUrl(), resolveMessage(exception), exception);
    }

    /**
     * 收集本次新增用例的 ID
     *
     * @param testCases      生成结果中的用例视图
     * @param createdCaseIds 已收集的用例 ID 集合
     */
    private void collectCreatedCaseIds(List<GeneratedTestCaseVO> testCases, Set<Long> createdCaseIds) {
        if (Objects.isNull(testCases)) {
            return;
        }
        for (GeneratedTestCaseVO testCase : testCases) {
            Long caseId = parseCaseId(Objects.isNull(testCase) ? null : testCase.getId());
            if (Objects.nonNull(caseId)) {
                createdCaseIds.add(caseId);
            }
        }
    }

    /**
     * 把新增用例补写为分析关联，供后续自动任务与打标使用
     * <p>
     * 关联失败只记录日志，不影响用例生成结果与状态回写
     *
     * @param analysisId     分析 ID
     * @param createdCaseIds 新增用例 ID 集合
     */
    private void linkGeneratedCases(Long analysisId, Set<Long> createdCaseIds) {
        if (createdCaseIds.isEmpty()) {
            return;
        }
        try {
            int linked = affectedCaseSelectionPort.linkGeneratedCases(
                    analysisId, new ArrayList<>(createdCaseIds));
            log.info("自动生成用例已关联分析：analysisId={}，created={}，linked={}",
                    analysisId, createdCaseIds.size(), linked);
        } catch (RuntimeException exception) {
            log.error("自动生成用例关联分析失败：analysisId={}，created={}",
                    analysisId, createdCaseIds.size(), exception);
        }
    }

    /**
     * 解析用例 ID 字符串
     *
     * @param id 用例 ID 字符串
     * @return 用例 ID，空白或非法时返回 null
     */
    private Long parseCaseId(String id) {
        if (Objects.isNull(id) || id.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(id.trim());
        } catch (NumberFormatException exception) {
            log.warn("忽略非法的自动生成用例 ID：id={}", id);
            return null;
        }
    }

    /**
     * 记录失败状态并触发告警，状态回写与告警失败互不影响
     *
     * @param analysisId 分析 ID
     * @param reason     失败原因
     */
    private void markFailedAndAlert(Long analysisId, String reason) {
        try {
            changeCaseGenerationStatePort.markFailed(analysisId, reason);
        } catch (RuntimeException exception) {
            log.error("回写用例生成失败状态异常：analysisId={}", analysisId, exception);
        }
        notifyAlert(analysisId, reason);
    }

    /**
     * 触发异常告警，告警通道失败不影响主流程
     *
     * @param analysisId 分析 ID
     * @param reason     告警原因
     */
    private void notifyAlert(Long analysisId, String reason) {
        try {
            caseGenerationAlertPort.alert(analysisId, reason);
        } catch (RuntimeException exception) {
            log.error("上报自动生成用例告警异常：analysisId={}，reason={}", analysisId, reason, exception);
        }
    }

    /**
     * 提取异常信息用于状态记录与告警
     *
     * @param exception 异常
     * @return 非空白异常信息
     */
    private String resolveMessage(Throwable exception) {
        String message = exception.getMessage();
        return Objects.nonNull(message) && !message.isBlank()
                ? message : exception.getClass().getSimpleName();
    }

    /**
     * 构造生成命令
     *
     * @param target 页面目标
     * @return 生成命令
     */
    private GenerateTestCasesCommand toCommand(ChangeCaseTarget target) {
        CaseScopeDTO scope = new CaseScopeDTO();
        scope.setScopeType(ScopeType.FRONTEND_PAGE.getCode());
        scope.setScopePathPattern(target.pageUrl());

        return BeanCopyUtils.copy(target, GenerateTestCasesCommand.class, (source, command) -> {
            command.setScopes(List.of(scope));
            command.setMaxCases(CHANGE_CASE_MAX_CASES_PER_TARGET);
            command.setPreview(false);
        });
    }
}
