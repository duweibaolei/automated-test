package com.dwl.service.execution.application.handler.task;

import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.dao.execution.mapper.task.TestTaskMapper;
import com.dwl.service.execution.application.vo.task.TaskOverviewVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 任务全局概览查询处理器
 * <p>
 * CQRS 读操作，直接按状态分组统计，不受分页影响
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        任务全局概览查询处理器
        
        CQRS 读操作，直接按状态分组统计，不受分页影响
        """)
public class TaskOverviewQueryHandler {

    private final TestTaskMapper testTaskMapper;

    /**
     * 处理任务全局概览查询
     *
     * @return 任务全局概览
     */
    public TaskOverviewVO handle() {
        List<Map<String, Object>> rows = testTaskMapper.selectStatusCounts();
        long running = 0L;
        long pending = 0L;
        long completed = 0L;
        long failed = 0L;
        long total = 0L;
        for (Map<String, Object> row : rows) {
            if (Objects.isNull(row)) {
                continue;
            }
            long count = toLong(row.get("cnt"));
            total += count;
            String status = String.valueOf(row.get("status"));
            if (ExecutionTaskStatus.RUNNING.getCode().equals(status)) {
                running = count;
            } else if (ExecutionTaskStatus.PENDING.getCode().equals(status)) {
                pending = count;
            } else if (ExecutionTaskStatus.COMPLETED.getCode().equals(status)) {
                completed = count;
            } else if (ExecutionTaskStatus.FAILED.getCode().equals(status)) {
                failed = count;
            }
        }
        return TaskOverviewVO.builder()
                .total(total)
                .running(running)
                .pending(pending)
                .completed(completed)
                .failed(failed)
                .build();
    }

    /**
     * 把统计列转换为 long
     *
     * @param value 统计值
     * @return 数值，无法识别时返回 0
     */
    private long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }
}
