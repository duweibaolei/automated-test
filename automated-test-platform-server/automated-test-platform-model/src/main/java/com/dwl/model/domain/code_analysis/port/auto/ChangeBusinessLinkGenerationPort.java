package com.dwl.model.domain.code_analysis.port.auto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 业务链路自动生成端口
 * <p>
 * 由模型层声明，由 service 模块实现；MQ 消费方只依赖本接口，不引用 service 与 dao。
 * 实现方按分析 ID 读取影响范围生成业务链路并绑定圈选用例，按 analysisId 幂等，
 * 没有可用影响范围或失败不得影响事件确认
 *
 * @Author ByDWL
 */
@Schema(description = """
        业务链路自动生成端口
        
        由模型层声明，由 service 模块实现；MQ 消费方只依赖本接口，不引用 service 与 dao。
        实现方按分析 ID 读取影响范围生成业务链路并绑定圈选用例，按 analysisId 幂等，
        没有可用影响范围或失败不得影响事件确认
        """)
public interface ChangeBusinessLinkGenerationPort {

    /**
     * 按变更分析自动生成业务链路
     *
     * @param analysisId 分析 ID
     * @return 业务链路 ID；已存在时返回已有链路 ID，无可用影响范围时返回 null
     */
    Long generateForAnalysis(Long analysisId);
}
