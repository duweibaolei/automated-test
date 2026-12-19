package com.dwl.service.execution.application.vo.execution;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 执行日志查询结果视图对象
 * <p>
 * 日志列表与执行终态标记一起返回，前端据此停止轮询
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        执行日志查询结果视图对象
        
        日志列表与执行终态标记一起返回，前端据此停止轮询
        """)
public class ExecutionLogsVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 日志列表
     */
    @Schema(description = "日志列表")
    @Builder.Default
    private List<ExecutionLogVO> logs = new ArrayList<>();

    /**
     * 执行是否已结束
     */
    @Schema(description = "执行是否已结束")
    private boolean finished;
}
