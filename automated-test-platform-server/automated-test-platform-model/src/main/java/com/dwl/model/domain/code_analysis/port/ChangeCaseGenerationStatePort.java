package com.dwl.model.domain.code_analysis.port;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 变更分析用例生成状态端口
 * <p>
 * 由模型层声明，由基础设施层实现；供自动生成用例的实现做分析级幂等：
 * 生成前以「compare-and-set」方式抢占 pending，只有抢占成功的消费者才调用 AI，
 * 重复投递或并发消费直接跳过
 *
 * @Author ByDWL
 */
@Schema(description = """
        变更分析用例生成状态端口
        
        由模型层声明，由基础设施层实现；供自动生成用例的实现做分析级幂等：
        生成前以「compare-and-set」方式抢占 pending，只有抢占成功的消费者才调用 AI，
        重复投递或并发消费直接跳过
        """)
public interface ChangeCaseGenerationStatePort {

    /**
     * 抢占用例生成状态
     * <p>
     * 仅当状态为 pending 或 NULL 时抢占成功并置为 generating
     *
     * @param analysisId 分析 ID
     * @return 抢占成功返回 true
     */
    boolean claim(Long analysisId);

    /**
     * 标记用例生成已完成
     *
     * @param analysisId 分析 ID
     * @param warning    部分页面失败时的告警摘要，全部成功时为空
     */
    void markGenerated(Long analysisId, String warning);

    /**
     * 标记用例生成已跳过
     *
     * @param analysisId 分析 ID
     */
    void markSkipped(Long analysisId);

    /**
     * 标记用例生成失败
     *
     * @param analysisId 分析 ID
     * @param reason     失败原因
     */
    void markFailed(Long analysisId, String reason);
}