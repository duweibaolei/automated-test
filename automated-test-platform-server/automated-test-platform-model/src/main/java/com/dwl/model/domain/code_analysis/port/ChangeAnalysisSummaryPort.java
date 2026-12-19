package com.dwl.model.domain.code_analysis.port;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 变更分析摘要补齐端口
 * <p>
 * 由模型层声明，由 service 模块实现；MQ 消费方只依赖本接口，不引用 service 与 dao
 * 实现必须自行处理 AI 不可用或超时并记录降级原因，不得因 AI 失败抛出异常影响事件确认
 *
 * @Author ByDWL
 */
@Schema(description = """
        变更分析摘要补齐端口
        
        由模型层声明，由 service 模块实现；MQ 消费方只依赖本接口，不引用 service 与 dao
        实现必须自行处理 AI 不可用或超时并记录降级原因，不得因 AI 失败抛出异常影响事件确认
        """)
public interface ChangeAnalysisSummaryPort {

    /**
     * 为指定分析补齐 AI 变更摘要
     * <p>
     * 幂等：已生成摘要的分析直接跳过；同一分析重复投递只会有一次写入成功
     *
     * @param analysisId 分析 ID
     */
    void generateSummary(Long analysisId);

}
