package com.dwl.model.domain.code_analysis.port.auto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 用例标签自动生成端口
 * <p>
 * 由模型层声明，由 service 模块实现；MQ 消费方只依赖本接口，不引用 service 与 dao。
 * 实现方按分析 ID 为圈选用例构建标签并幂等绑定，失败不得影响事件确认
 *
 * @Author ByDWL
 */
@Schema(description = """
        用例标签自动生成端口
        
        由模型层声明，由 service 模块实现；MQ 消费方只依赖本接口，不引用 service 与 dao。
        实现方按分析 ID 为圈选用例构建标签并幂等绑定，失败不得影响事件确认
        """)
public interface ChangeTagGenerationPort {

    /**
     * 按变更分析自动构建标签并绑定用例
     *
     * @param analysisId 分析 ID
     * @return 本次绑定的用例标签关系数量，没有可绑定用例时返回 0
     */
    int generateForAnalysis(Long analysisId);
}
