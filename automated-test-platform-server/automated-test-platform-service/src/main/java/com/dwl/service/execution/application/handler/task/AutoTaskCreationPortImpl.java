package com.dwl.service.execution.application.handler.task;

import com.dwl.common.enums.SourceType;
import com.dwl.model.domain.execution.port.task.AutoTaskCreationPort;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.task.CreateTestTaskCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.execution.ExecutionConstant.AUTO_ANALYSIS_TASK_NAME_PREFIX;
import static com.dwl.common.constant.execution.ExecutionConstant.AUTO_REGRESSION_TASK_NAME_PREFIX;

/**
 * 自动任务创建端口实现
 * <p>
 * 按 analysis_id 幂等：已存在 auto 来源任务时直接返回；否则创建 pending 任务，不触发执行。
 * 任务名固定为「变更分析自动任务-{analysisId}」
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        自动任务创建端口实现
        
        按 analysis_id 幂等：已存在 auto 来源任务时直接返回；否则创建 pending 任务，不触发执行。任务名固定为「变更分析自动任务-{analysisId}」
        """)
public class AutoTaskCreationPortImpl implements AutoTaskCreationPort {

    private final CreateTestTaskCommandHandler createTestTaskCommandHandler;
    private final TestTaskRepository testTaskRepository;

    /**
     * 按分析 ID 创建自动来源任务
     *
     * @param analysisId 变更分析 ID
     * @param caseIds    圈选出的用例 ID
     * @return 新任务 ID；已存在或入参无效时返回 null
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createAutoTask(Long analysisId, List<Long> caseIds) {
        if (Objects.isNull(analysisId) || Objects.isNull(caseIds) || caseIds.isEmpty()) {
            log.warn("自动任务已跳过，入参无效：analysisId={}，cases={}",
                    analysisId, Objects.isNull(caseIds) ? 0 : caseIds.size());
            return null;
        }
        if (testTaskRepository.existsByTriggerSourceAndAnalysisId(
                SourceType.AUTO.getCode(), analysisId)) {
            log.info("自动任务已存在，跳过创建：analysisId={}", analysisId);
            return null;
        }
        Long taskId = createTestTaskCommandHandler.handle(CreateTestTaskCommand.builder()
                .taskName(AUTO_ANALYSIS_TASK_NAME_PREFIX + analysisId)
                .triggerSource(SourceType.AUTO.getCode())
                .analysisId(analysisId)
                .caseIds(caseIds)
                .build());
        log.info("自动任务已创建：analysisId={}，taskId={}，cases={}",
                analysisId, taskId, caseIds.size());
        return taskId;
    }

    /**
     * 按分析 ID 创建人工触发的回归任务
     *
     * @param analysisId 变更分析 ID
     * @param taskName   任务名称；为空时使用默认名称
     * @param caseIds    纳入任务的用例 ID
     * @return 新任务 ID；入参无效时返回 null
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createRegressionTask(Long analysisId, String taskName, List<Long> caseIds) {
        if (Objects.isNull(analysisId) || Objects.isNull(caseIds) || caseIds.isEmpty()) {
            log.warn("回归任务已跳过，入参无效：analysisId={}，cases={}",
                    analysisId, Objects.isNull(caseIds) ? 0 : caseIds.size());
            return null;
        }
        String name = Objects.isNull(taskName) || taskName.isBlank()
                ? AUTO_REGRESSION_TASK_NAME_PREFIX + analysisId : taskName;
        Long taskId = createTestTaskCommandHandler.handle(CreateTestTaskCommand.builder()
                .taskName(name)
                .triggerSource(SourceType.AUTO.getCode())
                .analysisId(analysisId)
                .caseIds(caseIds)
                .build());
        log.info("回归任务已创建：analysisId={}，taskId={}，cases={}",
                analysisId, taskId, caseIds.size());
        return taskId;
    }
}
