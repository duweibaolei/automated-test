package com.dwl.service.execution.application.service.dispatch;

import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.port.context.CaseExecutionContext;
import com.dwl.model.domain.execution.port.context.EnvironmentContext;
import com.dwl.model.domain.execution.port.context.ExecutableCase;

import java.util.List;

/**
 * 执行派发计划
 * <p>
 * 承载「任务行锁之外」已完成的节点分配与用例、环境上下文读取结果，
 * 加锁事务内只按本计划做状态校验、校验报错与条件认领，不再发起额外查询
 *
 * @param items           已完成节点分配与上下文读取的派发项
 * @param nodeUnavailable 因无可用节点而未分配完本批待派发记录
 * @Author ByDWL
 */
public record DispatchPlan(List<PreparedDispatch> items, boolean nodeUnavailable) {

    /**
     * 单条派发准备结果
     *
     * @param execution      待派发执行记录
     * @param nodeId         分配到的执行节点 ID
     * @param executableCase 可执行用例，用例不存在时为 null
     * @param caseContext    用例上下文，可为 null
     * @param environment    执行环境，环境不存在时为 null
     * @param envResolved    是否解析出了环境 ID，任务与用例均未配置环境时为 false
     * @Author ByDWL
     */
    public record PreparedDispatch(TaskExecution execution, Long nodeId, ExecutableCase executableCase,
                                   CaseExecutionContext caseContext, EnvironmentContext environment,
                                   boolean envResolved) {
    }
}
