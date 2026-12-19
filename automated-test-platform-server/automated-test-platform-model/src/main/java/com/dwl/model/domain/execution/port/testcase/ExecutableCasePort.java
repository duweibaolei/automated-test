package com.dwl.model.domain.execution.port.testcase;

import com.dwl.model.domain.execution.port.context.ExecutableCase;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Collection;
import java.util.List;

/**
 * 可执行用例查询端口
 * <p>
 * 由执行管控域定义，测试管理域的基础设施层实现；执行域只读取「用例 + 步骤 + 元素定位」的
 * 最小执行定义，不直接依赖测试管理域的仓储或 Mapper
 *
 * @Author ByDWL
 */
@Schema(description = """
        可执行用例查询端口
        
        由执行管控域定义，测试管理域的基础设施层实现；执行域只读取「用例 + 步骤 + 元素定位」的
        最小执行定义，不直接依赖测试管理域的仓储或 Mapper
        """)
public interface ExecutableCasePort {

    /**
     * 按 ID 批量查询可执行用例
     *
     * @param caseIds 用例 ID 集合
     * @return 已存在的可执行用例，不存在或已删除的 ID 不会出现在结果中
     */
    List<ExecutableCase> findByIds(Collection<Long> caseIds);
}
