package com.dwl.service.quality.application.handler.report;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.quality.infrastructure.acl.source.ExecutionAttemptSupport;
import com.dwl.model.domain.quality.aggregate.TestReport;
import com.dwl.model.domain.quality.port.ReportSourcePort;
import com.dwl.model.domain.quality.port.TaskCompletionSnapshot;
import com.dwl.model.domain.quality.port.TaskExecutionSnapshot;
import com.dwl.model.domain.quality.port.TaskReportGenerationPort;
import com.dwl.model.domain.quality.repository.TestReportRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.execution.ExecutionConstant.TERMINAL_TASK_STATUSES;

/**
 * 报告生成命令处理器
 * <p>
 * 消费任务完成快照：仅 completed/failed 生成；同一执行次数已生成报告时直接返回既有 ID。
 * 落库冲突时先按代表执行记录回查，未命中则重新取号重试，保证重复触发不产生重复报告；
 * 同一任务的多次重跑会按执行次数分别生成报告，历史报告保留
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        报告生成命令处理器
        
        消费任务完成快照：仅 completed/failed 生成；同一执行次数已生成报告时直接返回既有 ID。落库冲突时先按代表执行记录回查，未命中则重新取号重试，保证重复触发不产生重复报告；同一任务的多次重跑会按执行次数分别生成报告，历史报告保留
        """)
public class ReportGenerationHandler implements TaskReportGenerationPort {

    /**
     * 报告生成最大尝试次数
     */
    private static final int MAX_GENERATION_ATTEMPTS = 3;

    private final TestReportRepository testReportRepository;
    private final ReportSourcePort reportSourcePort;
    private final ReportGenerationTransaction reportGenerationTransaction;

    /**
     * 为已完成任务生成测试报告
     *
     * @param snapshot 任务完成快照
     * @return 报告 ID，状态不满足时返回 null
     */
    @Override
    public Long generate(TaskCompletionSnapshot snapshot) {
        if (Objects.isNull(snapshot) || Objects.isNull(snapshot.taskId())) {
            log.warn("跳过报告生成，任务快照为空");
            return null;
        }
        if (!TERMINAL_TASK_STATUSES.contains(snapshot.status())) {
            log.info("跳过报告生成，任务状态不符合条件：taskId={}，status={}",
                    snapshot.taskId(), snapshot.status());
            return null;
        }

        int attemptNo = ExecutionAttemptSupport.attemptOf(snapshot.attemptNo());
        List<TaskExecutionSnapshot> executions = reportSourcePort
                .findTaskExecutions(snapshot.taskId(), attemptNo);
        if (executions.isEmpty()) {
            log.info("跳过报告生成，无执行记录：taskId={}，attempt={}",
                    snapshot.taskId(), attemptNo);
            return null;
        }
        Long executionId = executions.get(executions.size() - 1).executionId();
        TestReport existing = testReportRepository.findByExecutionId(executionId);
        if (Objects.nonNull(existing)) {
            log.info("跳过报告生成，报告已存在：taskId={}，executionId={}",
                    snapshot.taskId(), executionId);
            return existing.getId();
        }

        LocalDate reportDate = Objects.isNull(snapshot.endTime())
                ? LocalDate.now() : snapshot.endTime().toLocalDate();
        for (int attempt = 1; attempt <= MAX_GENERATION_ATTEMPTS; attempt++) {
            try {
                return reportGenerationTransaction.persist(snapshot, reportDate);
            } catch (DuplicateKeyException e) {
                TestReport concurrent = testReportRepository.findByExecutionId(executionId);
                if (Objects.nonNull(concurrent)) {
                    log.info("报告已由并发消费者生成：taskId={}，executionId={}",
                            snapshot.taskId(), executionId);
                    return concurrent.getId();
                }
                log.warn("报告唯一键冲突，准备重试：taskId={}，executionId={}，attempt={}",
                        snapshot.taskId(), executionId, attempt);
            }
        }
        throw new BusinessException(ErrorCode.CONFLICT, "报告编号生成冲突，请重试");
    }
}
