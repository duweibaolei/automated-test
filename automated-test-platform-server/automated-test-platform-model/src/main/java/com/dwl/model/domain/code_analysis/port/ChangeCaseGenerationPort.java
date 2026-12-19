package com.dwl.model.domain.code_analysis.port;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 自动生成用例端口
 * <p>
 * 由模型层声明，由 service 模块实现；MQ 消费方只依赖本接口，不引用 service 与 dao。
 * 实现方按分析 ID 解析页面目标并复用既有生成编排落库，单目标失败只记录并继续，
 * 不得因 AI 不可用或单个页面失败影响事件确认
 *
 * @Author ByDWL
 */
@Schema(description = """
        自动生成用例端口
        
        由模型层声明，由 service 模块实现；MQ 消费方只依赖本接口，不引用 service 与 dao。
        实现方按分析 ID 解析页面目标并复用既有生成编排落库，单目标失败只记录并继续，
        不得因 AI 不可用或单个页面失败影响事件确认
        """)
public interface ChangeCaseGenerationPort {

    /**
     * 按分析结果自动生成用例并落库
     *
     * @param analysisId 分析 ID
     * @return 本次实际创建的用例数量
     */
    int generateForAnalysis(Long analysisId);
}
