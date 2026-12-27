package com.dwl.model.domain.test_management.port;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Optional;

/**
 * 变更分析风险等级查询端口
 * <p>
 * 声明在测试管理域（消费方），由代码分析域的 ACL 实现，供自动打标按分析风险等级绑定风险标签；
 * 跨域只读统一走端口，禁止直接依赖代码分析域 Mapper
 *
 * @Author ByDWL
 */
@Schema(description = """
        变更分析风险等级查询端口
        
        声明在测试管理域（消费方），由代码分析域的 ACL 实现，供自动打标按分析风险等级绑定风险标签；
        跨域只读统一走端口，禁止直接依赖代码分析域 Mapper
        """)
public interface AnalysisRiskQueryPort {

    /**
     * 查询分析生效的风险等级
     * <p>
     * 人工调整值优先，未调整时取 AI 评估值
     *
     * @param analysisId 分析 ID
     * @return 风险等级编码，分析不存在或未评估时返回空
     */
    Optional<String> findEffectiveRiskLevel(Long analysisId);
}
