package com.dwl.service.execution.application.handler.execution.query;

import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.dao.execution.mapper.execution.TaskExecutionMapper;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.port.execution.ExecutionLogEntry;
import com.dwl.model.domain.execution.port.execution.log.ExecutionLogStore;
import com.dwl.service.execution.application.vo.execution.ExecutionLogVO;
import com.dwl.service.execution.application.vo.execution.ExecutionLogsVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.execution.ExecutionConstant.EXECUTION_LOG_DEFAULT_LIMIT;
import static com.dwl.common.constant.execution.ExecutionConstant.EXECUTION_LOG_MAX_LIMIT;

/**
 * 执行日志查询处理器
 * <p>
 * 读路径：从日志存储按序号增量读取，直接返回视图对象，不做聚合校验
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExecutionLogQueryHandler {

    /** 协作依赖：{@link ExecutionLogStore} */
    private final ExecutionLogStore executionLogStore;
    /** 协作依赖：{@link TaskExecutionMapper} */
    private final TaskExecutionMapper taskExecutionMapper;

    /**
     * 条目转视图对象
     *
     * @param entry 日志条目
     * @return 视图对象
     */
    private static ExecutionLogVO toVo(ExecutionLogEntry entry) {
        return BeanCopyUtils.copy(entry, ExecutionLogVO.class);
    }

    /**
     * 查询执行日志
     *
     * @param executionId 执行记录 ID
     * @param afterSeq    起始序号（不含）
     * @param limit       最大返回条数
     * @return 日志列表与终态标记
     */
    public ExecutionLogsVO handle(Long executionId, Long afterSeq, Integer limit) {
        long startSeq = Objects.isNull(afterSeq) ? 0L : afterSeq;
        int size = Objects.isNull(limit)
                ? EXECUTION_LOG_DEFAULT_LIMIT : Math.min(Math.max(limit, 1), EXECUTION_LOG_MAX_LIMIT);
        List<ExecutionLogVO> logs = executionLogStore.listAfter(executionId, startSeq, size).stream()
                .map(ExecutionLogQueryHandler::toVo)
                .toList();
        return ExecutionLogsVO.builder()
                .logs(logs)
                .finished(isFinished(executionId))
                .build();
    }

    /**
     * 判断执行记录是否已结束
     * <p>
     * 只把 pending/running 视为未结束；记录不存在时视为已结束，避免前端对无效 ID 持续轮询
     *
     * @param executionId 执行记录 ID
     * @return 是否已结束
     */
    private boolean isFinished(Long executionId) {
        TaskExecution execution = taskExecutionMapper.selectById(executionId);
        if (Objects.isNull(execution)) {
            log.warn("查询执行日志时执行记录不存在：executionId={}", executionId);
            return true;
        }
        String status = execution.getStatus();
        return !Objects.equals(status, ExecutionTaskStatus.PENDING.getCode())
                && !Objects.equals(status, ExecutionTaskStatus.RUNNING.getCode());
    }
}
