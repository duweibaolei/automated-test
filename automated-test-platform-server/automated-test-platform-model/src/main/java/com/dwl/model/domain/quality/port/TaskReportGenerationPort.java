package com.dwl.model.domain.quality.port;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 任务报告生成端口
 * <p>
 * 由质量报表域声明，由 service 模块实现；MQ 消费方只依赖本接口，
 * 不引用 service 与 dao
 *
 * @Author ByDWL
 */
@Schema(description = """
        任务报告生成端口
        
        由质量报表域声明，由 service 模块实现；MQ 消费方只依赖本接口，
        不引用 service 与 dao
        """)
public interface TaskReportGenerationPort {

    /**
     * 为已完成任务生成测试报告
     * <p>
     * 同一任务已存在报告时直接返回既有报告 ID，不重复落库
     *
     * @param snapshot 任务完成快照
     * @return 报告 ID，任务状态不满足时返回 null
     */
    Long generate(TaskCompletionSnapshot snapshot);
}
