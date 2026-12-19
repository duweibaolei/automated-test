package com.dwl.model.domain.execution.port.execution.log;

import com.dwl.model.domain.execution.port.execution.ExecutionLogEntry;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 执行过程日志存储端口
 * <p>
 * 实时执行日志的写入与增量读取；具体实现可以是 Redis 等外部存储，
 * 领域层不感知存储介质与保留策略
 *
 * @Author ByDWL
 */
@Schema(description = """
        执行过程日志存储端口
        
        实时执行日志的写入与增量读取；具体实现可以是 Redis 等外部存储，
        领域层不感知存储介质与保留策略
        """)
public interface ExecutionLogStore {

    /**
     * 追加一条日志
     *
     * @param entry 日志条目
     */
    void append(ExecutionLogEntry entry);

    /**
     * 读取指定序号之后的新增日志
     *
     * @param executionId 执行记录 ID
     * @param afterSeq    起始序号（不含）
     * @param limit       最大返回条数
     * @return 日志条目列表，按序号升序
     */
    List<ExecutionLogEntry> listAfter(Long executionId, long afterSeq, int limit);
}
