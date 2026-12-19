package com.dwl.model.domain.code_analysis.port;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;

/**
 * 受影响用例查询端口
 * <p>
 * 代码分析域对测试管理域用例数据的只读端口，由基础设施层通过 ACL 实现，
 * 避免应用层跨域直接依赖测试管理域的 Mapper 与实体
 *
 * @Author ByDWL
 */
@Schema(description = """
        受影响用例查询端口
        
        代码分析域对测试管理域用例数据的只读端口，由基础设施层通过 ACL 实现，
        避免应用层跨域直接依赖测试管理域的 Mapper 与实体
        """)
public interface AffectedCaseQueryPort {

    /**
     * 按分析 ID 批量统计受影响用例
     *
     * @param analysisIds 分析 ID 列表
     * @return 分析 ID 到用例统计的映射
     */
    Map<Long, AffectedCaseStatistics> countByAnalysisIds(List<Long> analysisIds);

    /**
     * 查询分析下的受影响用例记录
     *
     * @param analysisId     分析 ID
     * @param affectedType   影响类型，可为空
     * @param handlingStatus 处理状态（可为空）
     * @return 受影响用例记录列表
     */
    List<AffectedCaseRecord> findAffectedCases(Long analysisId, String affectedType, String handlingStatus);
}
