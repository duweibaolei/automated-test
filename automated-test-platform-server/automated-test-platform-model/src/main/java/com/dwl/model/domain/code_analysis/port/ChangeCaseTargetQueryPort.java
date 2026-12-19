package com.dwl.model.domain.code_analysis.port;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 自动生成用例目标查询端口
 * <p>
 * 代码分析域声明、测试管理域 ACL 实现的只读端口：按分析 ID 复用圈选结果，
 * 把受影响用例声明的 frontend_page 范围解析为自动生成用例的页面目标。
 * 解析不到页面时返回空列表，不伪造 URL。
 *
 * @Author ByDWL
 */
@Schema(description = """
        自动生成用例目标查询端口
        
        代码分析域声明、测试管理域 ACL 实现的只读端口：按分析 ID 复用圈选结果，
        把受影响用例声明的 frontend_page 范围解析为自动生成用例的页面目标。
        解析不到页面时返回空列表，不伪造 URL。
        """)
public interface ChangeCaseTargetQueryPort {

    /**
     * 解析自动生成用例的页面目标
     *
     * @param analysisId 分析 ID
     * @return 按用例圈选顺序去重后的页面目标
     */
    List<ChangeCaseTarget> resolveTargets(Long analysisId);
}
