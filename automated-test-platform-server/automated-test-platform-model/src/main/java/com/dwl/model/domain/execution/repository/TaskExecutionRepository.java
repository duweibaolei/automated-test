package com.dwl.model.domain.execution.repository;

import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 任务执行记录仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层；执行记录与步骤结果属于同一聚合，
 * 保存聚合根时同步写入新增的步骤结果
 *
 * @Author ByDWL
 */
@Schema(description = """
        任务执行记录仓储接口
        
        定义在领域层，实现在基础设施层；执行记录与步骤结果属于同一聚合，
        保存聚合根时同步写入新增的步骤结果
        """)
public interface TaskExecutionRepository extends Repository<TaskExecution, Long> {

    /**
     * 查询任务下的全部执行记录
     *
     * @param taskId 任务 ID
     * @return 执行记录列表
     */
    List<TaskExecution> findByTaskId(Long taskId);

    /**
     * 查询任务指定执行次数下的执行记录
     * <p>
     * 同一任务重跑会产生多次执行记录，进度聚合与报告只应统计当前执行次数
     *
     * @param taskId    任务 ID
     * @param attemptNo 执行次数
     * @return 执行记录列表
     */
    List<TaskExecution> findByTaskIdAndAttemptNo(Long taskId, Integer attemptNo);

    /**
     * 批量保存执行记录 (新增)
     *
     * @param executions 执行记录列表
     * @return 回填 ID 后的执行记录列表
     */
    List<TaskExecution> saveAll(List<TaskExecution> executions);

    /**
     * 受理节点回传的执行结果
     * <p>
     * 仅当执行记录仍处于 pending/running 时更新，影响 0 行说明结果已被受理过或已被取消，
     * 调用方据此跳过重复投递；更新成功后写入本次新增的步骤结果
     *
     * @param execution 已完成状态迁移的执行记录
     * @return 受理成功返回 true
     */
    boolean acceptResult(TaskExecution execution);

    /**
     * 受理迟到的真实终态结果
     * <p>
     * 仅当记录仍是超时回收扫描写入的 error（错误信息等于固定超时回收文案）时才更新，
     * 非超时错误与已受理终态不会被覆盖；条件更新保证同一结果重复投递只生效一次
     *
     * @param execution 已应用终态的执行记录
     * @return 受理成功返回 true
     */
    boolean acceptLateResult(TaskExecution execution);

    /**
     * 条件取消仍处于非终态的执行记录
     * <p>
     * 仅当记录仍为 pending/running 时置为 cancelled 并写入结束时间；影响 0 行说明记录
     * 已被结果受理或已被取消，调用方不得再投递取消指令
     *
     * @param execution 已置为 cancelled 的执行记录
     * @return 取消成功返回 true
     */
    boolean cancelIfActive(TaskExecution execution);

    /**
     * 判断执行记录是否已有步骤结果
     *
     * @param executionId 执行记录 ID
     * @return 已存在返回 true
     */
    boolean existsStepResult(Long executionId);

    /**
     * 查询存在超时 pending 执行记录的任务 ID
     * <p>
     * 仅返回运行中任务当前执行轮次下、创建时间早于阈值的 pending 记录所属任务，
     * 供周期巡检补派发使用
     *
     * @param threshold 创建时间阈值
     * @param limit     最多返回任务数
     * @return 任务 ID 列表
     */
    List<Long> findRedispatchTaskIds(LocalDateTime threshold, int limit);

    /**
     * 查询执行超时的 running 执行记录
     * <p>
     * 结果或指令消息丢失、节点离线超过消息存活时间后，执行记录会永久停在 running；
     * 本查询找出运行中任务当前执行轮次下开始时间早于阈值的记录，供超时回收
     *
     * @param threshold 超时阈值
     * @param limit     最多返回记录数
     * @return 超时执行记录列表
     */
    List<TaskExecution> findTimeoutRunningExecutions(LocalDateTime threshold, int limit);

    /**
     * 条件回收超时的执行记录
     * <p>
     * 仅当记录仍为 running 且已超过阈值时置为 error，影响 0 行说明记录已被结果受理
     * 或已被其他扫描方回收；回收与补派发通过状态条件互斥，不会重复派发同一条记录
     *
     * @param executionId  执行记录 ID
     * @param threshold    超时阈值
     * @param now          回收时间
     * @param errorMessage 回收原因
     * @return 回收成功返回 true
     */
    boolean recoverTimeoutExecution(Long executionId, LocalDateTime threshold,
                                    LocalDateTime now, String errorMessage);

    /**
     * 原子认领执行记录用于派发
     * <p>
     * 仅当记录仍为 pending 时更新为 running 并写入节点与开始时间；影响 0 行说明已被
     * 其他派发方认领，调用方应跳过投递，避免同一记录被重复派发
     *
     * @param execution 已置为 running 的执行记录
     * @return 认领成功返回 true
     */
    boolean claimForDispatch(TaskExecution execution);

    /**
     * 统计各节点正在执行的任务数
     * <p>
     * 供派发时对比心跳上报的 inFlight，观测并发估算偏差
     *
     * @param nodeIds 节点 ID 列表
     * @return 节点 ID 到正在执行数的映射，无记录的节点不出现
     */
    Map<Long, Integer> countRunningByNodeIds(Collection<Long> nodeIds);
}
