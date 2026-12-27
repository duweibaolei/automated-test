package com.dwl.service.execution.application.query.node;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 执行节点概览查询
 * <p>
 * 概览为全局聚合查询，当前无需筛选条件；保留独立查询对象以对齐 CQRS 读模型
 *
 * @Author ByDWL
 */
@Schema(description = """
        执行节点概览查询
        
        概览为全局聚合查询，当前无需筛选条件；保留独立查询对象以对齐 CQRS 读模型
        """)
public class ExecNodeOverviewQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
