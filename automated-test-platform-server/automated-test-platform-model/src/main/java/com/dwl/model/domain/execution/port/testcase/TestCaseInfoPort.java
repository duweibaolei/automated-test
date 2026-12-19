package com.dwl.model.domain.execution.port.testcase;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Collection;
import java.util.List;

/**
 * 用例信息查询端口
 * <p>
 * 由执行管控域定义，测试管理域的基础设施层实现；执行域只读取用例的标识与展示信息，
 * 不直接依赖测试管理域的仓储或 Mapper
 *
 * @Author ByDWL
 */
@Schema(description = """
        用例信息查询端口
        
        由执行管控域定义，测试管理域的基础设施层实现；执行域只读取用例的标识与展示信息，
        不直接依赖测试管理域的仓储或 Mapper
        """)
public interface TestCaseInfoPort {

    /**
     * 按 ID 批量查询用例信息
     *
     * @param caseIds 用例 ID 集合
     * @return 已存在的用例信息，不存在或已删除的 ID 不会出现在结果中
     */
    List<TestCaseInfo> findByIds(Collection<Long> caseIds);
}
