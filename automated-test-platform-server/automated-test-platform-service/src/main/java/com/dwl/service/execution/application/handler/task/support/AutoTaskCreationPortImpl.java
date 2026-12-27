package com.dwl.service.execution.application.handler.task.support;

import com.dwl.common.enums.SourceType;
import com.dwl.model.domain.execution.port.environment.ExecutionEnvironmentPort;
import com.dwl.model.domain.execution.port.task.AutoTaskCreationPort;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.lifecycle.TriggerTestTaskCommand;
import com.dwl.service.execution.application.command.task.CreateTestTaskCommand;
import com.dwl.service.execution.application.handler.execution.command.TriggerTestTaskCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.execution.ExecutionConstant.AUTO_ANALYSIS_TASK_NAME_PREFIX;
import static com.dwl.common.constant.execution.ExecutionConstant.AUTO_REGRESSION_TASK_NAME_PREFIX;
import com.dwl.service.execution.application.handler.task.command.task.CreateTestTaskCommandHandler;

/**
 * 自动任务创建端口实现
 * <p>
 * 按 analysis_id 幂等：已存在 auto 来源任务时直接返回；创建时解析默认启用环境写入 envId，
 * 创建成功后自动触发执行，触发失败记录日志并保留 pending 任务等待人工或后续触发
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        自动任务创建端口实现
        
        按 analysis_id 幂等：已存在 auto 来源任务时直接返回；创建时解析默认启用环境写入 envId，
        创建成功后自动触发执行，触发失败记录日志并保留 pending 任务等待人工或后续触发
        """)
public class AutoTaskCreationPortImpl implements AutoTaskCreationPort {

    /** 协作依赖：{@link CreateTestTaskCommandHandler} */
    private final CreateTestTaskCommandHandler createTestTaskCommandHandler;
    /** 协作依赖：{@link TestTaskRepository} */
    private final TestTaskRepository testTaskRepository;
    /** 协作依赖：{@link ExecutionEnvironmentPort} */
    private final ExecutionEnvironmentPort executionEnvironmentPort;
    /** 协作依赖：{@link TriggerTestTaskCommandHandler} */
    private final TriggerTestTaskCommandHandler triggerTestTaskCommandHandler;

    /**
     * 按分析 ID 创建自动来源任务并触发执行
     *
     * @param analysisId 变更分析 ID
     * @param caseIds    圈选出的用例 ID
     * @return 新任务 ID；已存在或入参无效时返回 null
     */
    @Override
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
        Long envId = executionEnvironmentPort.findDefaultEnabledEnvironmentId().orElse(null);
        Long taskId = createTestTaskCommandHandler.handle(CreateTestTaskCommand.builder()
                .taskName(AUTO_ANALYSIS_TASK_NAME_PREFIX + analysisId)
                .triggerSource(SourceType.AUTO.getCode())
                .analysisId(analysisId)
                .envId(envId)
                .caseIds(caseIds)
                .build());
        log.info("自动任务已创建：analysisId={}，taskId={}，envId={}，cases={}",
                analysisId, taskId, envId, caseIds.size());
        triggerAutoTask(analysisId, taskId);
        return taskId;
    }

    /**
     * 触发自动任务，失败时保留 pending 任务不向外抛出
     * <p>
     * 任务创建与触发均在各自事务内完成，此处捕获触发异常不会污染已提交的任务创建事务
     *
     * @param analysisId 变更分析 ID
     * @param taskId     任务 ID
     */
    private void triggerAutoTask(Long analysisId, Long taskId) {
        try {
            triggerTestTaskCommandHandler.handle(TriggerTestTaskCommand.builder().taskId(taskId).build());
            log.info("自动任务已触发：analysisId={}，taskId={}", analysisId, taskId);
        } catch (RuntimeException exception) {
            log.error("自动任务触发失败，任务保留待执行状态：analysisId={}，taskId={}",
                    analysisId, taskId, exception);
        }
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
        Long envId = executionEnvironmentPort.findDefaultEnabledEnvironmentId().orElse(null);
        Long taskId = createTestTaskCommandHandler.handle(CreateTestTaskCommand.builder()
                .taskName(name)
                .triggerSource(SourceType.AUTO.getCode())
                .analysisId(analysisId)
                .envId(envId)
                .caseIds(caseIds)
                .build());
        log.info("回归任务已创建：analysisId={}，taskId={}，envId={}，cases={}",
                analysisId, taskId, envId, caseIds.size());
        return taskId;
    }
}
