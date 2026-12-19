package com.dwl.model.domain.test_management.port;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 影响范围查询端口
 * <p>
 * 声明在测试管理域（消费方），由代码分析域的 ACL 实现，供业务链路重建读取某次分析的
 * 影响范围；跨域只读统一走端口，禁止直接依赖代码分析域 Mapper。
 *
 * @Author ByDWL
 */
@Schema(description = """
        影响范围查询端口
        
        声明在测试管理域（消费方），由代码分析域的 ACL 实现，供业务链路重建读取某次分析的
        影响范围；跨域只读统一走端口，禁止直接依赖代码分析域 Mapper。
        """)
public interface AffectedScopeQueryPort {

    /**
     * 查询某次分析的影响范围快照
     * <p>
     * 只返回可用于重建依赖图的条目：排除符号级条目与空路径，已逻辑删除的条目不返回。
     *
     * @param analysisId 分析 ID
     * @return 影响范围快照，按条目 ID 升序
     */
    List<AffectedScopeSnapshot> findScopeSnapshots(Long analysisId);
}
