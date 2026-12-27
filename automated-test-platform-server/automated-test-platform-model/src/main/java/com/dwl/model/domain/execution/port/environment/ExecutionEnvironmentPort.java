package com.dwl.model.domain.execution.port.environment;

import com.dwl.model.domain.execution.port.context.CaseExecutionContext;
import com.dwl.model.domain.execution.port.context.EnvironmentContext;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/**
 * 执行环境上下文查询端口
 * <p>
 * 由执行管控域定义，基础设施层通过 ACL 读取系统域环境与测试管理域变量/数据集；
 * 执行域不直接依赖任何 Mapper 或聚合根
 *
 * @Author ByDWL
 */
@Schema(description = """
        执行环境上下文查询端口
        
        由执行管控域定义，基础设施层通过 ACL 读取系统域环境与测试管理域变量/数据集；
        执行域不直接依赖任何 Mapper 或聚合根
        """)
public interface ExecutionEnvironmentPort {

    /**
     * 查询环境上下文
     *
     * @param envId 环境 ID
     * @return 环境存在时返回上下文，不存在或已删除返回空
     */
    Optional<EnvironmentContext> findEnvironment(Long envId);

    /**
     * 批量查询用例上下文
     *
     * @param caseIds 用例 ID 集合
     * @return 用例 ID 到上下文的映射，不存在的用例不会出现在结果中
     */
    Map<Long, CaseExecutionContext> findCaseContexts(Collection<Long> caseIds);

    /**
     * 查询默认启用环境 ID
     * <p>
     * 按启用状态过滤并按 ID 升序取第一条，供自动任务在未指定环境时使用
     *
     * @return 默认启用环境 ID，没有启用环境时返回空
     */
    Optional<Long> findDefaultEnabledEnvironmentId();
}