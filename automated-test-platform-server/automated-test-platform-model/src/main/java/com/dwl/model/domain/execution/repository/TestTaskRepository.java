package com.dwl.model.domain.execution.repository;

import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.execution.aggregate.TestTask;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 测试任务仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层；保存聚合根时同步写入任务与用例关联
 *
 * @Author ByDWL
 */
@Schema(description = """
        测试任务仓储接口
        
        定义在领域层，实现在基础设施层；保存聚合根时同步写入任务与用例关联
        """)
public interface TestTaskRepository extends Repository<TestTask, Long> {

    /**
     * 按 ID 查找任务并加载用例关联
     * <p>
     * 触发执行需要聚合内的用例清单，findById 只返回任务本身
     *
     * @param id 任务 ID
     * @return 任务聚合根，未找到返回 null
     */
    TestTask findWithCaseRelationsById(Long id);

    /**
     * 按 ID 加行锁查询任务
     * <p>
     * 供派发事务内二次校验任务状态：加锁读与取消任务的状态更新串行化，取消先提交时
     * 派发方能看到最新状态并放弃投递
     *
     * @param id 任务 ID
     * @return 任务聚合根，未找到返回 null
     */
    TestTask findByIdForUpdate(Long id);

    /**
     * 判断任务编号是否存在
     *
     * @param taskNo 任务编号
     * @return 存在返回 true
     */
    boolean existsByTaskNo(String taskNo);

    /**
     * 生成下一个任务编号
     * <p>
     * 取库内已有最大流水号加一，已逻辑删除的记录同样参与计算，避免编号复用撞唯一键
     *
     * @return 形如 TK-0001 的任务编号
     */
    String nextTaskNo();

    /**
     * 仅当任务仍处于允许的状态时更新
     * <p>
     * 用于取消等状态变更，避免并发请求覆盖彼此；返回 false 表示状态已被其他请求推进
     *
     * @param task            任务聚合根
     * @param allowedStatuses 允许的当前状态
     * @return 更新成功返回 true
     */
    boolean updateStatusIfCurrent(TestTask task, Collection<String> allowedStatuses);

    /**
     * 查询全部定时任务模板
     * <p>
     * 仅返回 `trigger_source=scheduled` 且 `schedule_cron` 非空的记录；调度器据此按 CRON
     * 生成一次性任务实例 (实例不携带 CRON，不会再次参与扫描)
     *
     * @return 定时任务模板列表
     */
    List<TestTask> findScheduledTasks();

    /**
     * 初始化定时模板的下次触发时间
     * <p>
     * 仅当 `next_fire_time` 仍为空时写入，多个实例同时初始化只有一方成功
     *
     * @param id   任务 ID
     * @param next 下次触发时间
     * @return 写入成功返回 true
     */
    boolean initNextFireTime(Long id, LocalDateTime next);

    /**
     * 原子抢占下一次触发时间
     * <p>
     * 仅当 `next_fire_time` 仍等于期望值时才推进，影响 1 行表示抢占成功；
     * 多实例同时到点时只有一个实例能触发
     *
     * @param id       任务 ID
     * @param expected 期望的当前触发时间
     * @param next     推进后的下一次触发时间
     * @return 抢占成功返回 true
     */
    boolean claimNextFireTime(Long id, LocalDateTime expected, LocalDateTime next);

    /**
     * 回退定时模板的下一次触发时间
     * <p>
     * 抢占后触发失败且未能留下可复用实例时调用，仅当 `next_fire_time` 仍等于抢占后的值
     * 才写回旧值，使下一轮扫描重新触发；多实例并发时不会覆盖其他实例的推进结果
     *
     * @param id       任务 ID
     * @param expected 抢占后写入的下次触发时间
     * @param previous 回退后的下次触发时间
     * @return 回退成功返回 true
     */
    boolean releaseNextFireTime(Long id, LocalDateTime expected, LocalDateTime previous);

    /**
     * 判断指定来源与分析 ID 的任务是否已存在
     * <p>
     * 用于自动来源任务的按分析幂等，避免重复投递创建多个任务
     *
     * @param triggerSource 触发来源
     * @param analysisId    变更分析 ID
     * @return 已存在返回 true
     */
    boolean existsByTriggerSourceAndAnalysisId(String triggerSource, Long analysisId);

    /**
     * 整体替换任务关联用例 (差异同步)
     * <p>
     * 新增的关联插入，不再需要的关联逻辑删除，已删除但重新关联的行复活；
     * 返回去重后的最终关联数量，供聚合根回写冗余计数
     *
     * @param taskId  任务 ID
     * @param caseIds 目标用例 ID 列表 (已去重)
     * @return 最终关联数量
     */
    int syncCaseRelations(Long taskId, List<Long> caseIds);
}
