package com.dwl.dao.execution.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dwl.common.enums.DeletedStatus;
import com.dwl.common.enums.SourceType;
import com.dwl.dao.execution.mapper.task.TaskCaseRelationMapper;
import com.dwl.dao.execution.mapper.task.TestTaskMapper;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.entity.TaskCaseRelation;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

import static com.dwl.common.constant.common.BizNoConstant.SEQUENCE_FORMAT;
import static com.dwl.common.constant.execution.ExecutionConstant.TASK_NO_PREFIX;

/**
 * 测试任务仓储实现
 * <p>
 * 基础设施层，实现领域层的 TestTaskRepository 接口；保存聚合根时同步写入任务与用例关联。
 *
 * @Author ByDWL
 */
@Schema(description = """
        测试任务仓储实现
        
        基础设施层，实现领域层的 TestTaskRepository 接口；保存聚合根时同步写入任务与用例关联。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class TestTaskRepositoryImpl implements TestTaskRepository {

    private final TestTaskMapper testTaskMapper;
    private final TaskCaseRelationMapper taskCaseRelationMapper;

    /**
     * 根据 ID 查找任务
     *
     * @param id 任务 ID
     * @return 任务聚合根，未找到返回 null
     */
    @Override
    public TestTask findById(Long id) {
        return testTaskMapper.selectById(id);
    }

    /**
     * 按 ID 加行锁查询任务
     *
     * @param id 任务 ID
     * @return 任务聚合根，未找到返回 null
     */
    @Override
    public TestTask findByIdForUpdate(Long id) {
        if (Objects.isNull(id)) {
            return null;
        }
        return testTaskMapper.selectByIdForUpdate(id);
    }

    /**
     * 根据 ID 查找任务并加载用例关联
     *
     * @param id 任务 ID
     * @return 任务聚合根，未找到返回 null
     */
    @Override
    public TestTask findWithCaseRelationsById(Long id) {
        TestTask testTask = testTaskMapper.selectById(id);
        if (Objects.isNull(testTask)) {
            return null;
        }
        testTask.setCaseRelations(taskCaseRelationMapper.selectList(
                new LambdaQueryWrapper<TaskCaseRelation>()
                        .eq(TaskCaseRelation::getTaskId, id)
                        .orderByAsc(TaskCaseRelation::getId)));
        return testTask;
    }

    /**
     * 保存任务（新增或更新，含新增的用例关联）
     *
     * @param testTask 任务聚合根
     * @return 保存后的任务
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TestTask save(TestTask testTask) {
        testTaskMapper.insertOrUpdate(testTask);
        for (TaskCaseRelation relation : testTask.getCaseRelations()) {
            if (Objects.isNull(relation.getId())) {
                relation.setTaskId(testTask.getId());
                taskCaseRelationMapper.insert(relation);
            }
        }
        return testTask;
    }

    /**
     * 根据 ID 删除任务（逻辑删除）
     *
     * @param id 任务 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        // 逻辑删除由 MyBatis-Plus 全局配置处理
        testTaskMapper.deleteById(id);
    }

    /**
     * 判断任务是否存在
     *
     * @param id 任务 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return testTaskMapper.exists(new LambdaQueryWrapper<TestTask>().eq(TestTask::getId, id));
    }

    /**
     * 判断任务编号是否存在
     *
     * @param taskNo 任务编号
     * @return 存在返回 true
     */
    @Override
    public boolean existsByTaskNo(String taskNo) {
        return testTaskMapper.exists(new LambdaQueryWrapper<TestTask>().eq(TestTask::getTaskNo, taskNo));
    }

    /**
     * 生成下一个任务编号
     *
     * @return 形如 TK-0001 的任务编号
     */
    @Override
    public String nextTaskNo() {
        Long maxNumber = testTaskMapper.selectMaxTaskNoNumber(TASK_NO_PREFIX);
        long nextNumber = (Objects.isNull(maxNumber) ? 0L : maxNumber) + 1L;
        return TASK_NO_PREFIX + String.format(SEQUENCE_FORMAT, nextNumber);
    }

    /**
     * 仅当任务仍处于允许的状态时更新
     *
     * @param task            任务聚合根
     * @param allowedStatuses 允许的当前状态
     * @return 更新成功返回 true
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateStatusIfCurrent(TestTask task, Collection<String> allowedStatuses) {
        if (Objects.isNull(task.getId()) || Objects.isNull(allowedStatuses) || allowedStatuses.isEmpty()) {
            return false;
        }
        LambdaUpdateWrapper<TestTask> wrapper = new LambdaUpdateWrapper<TestTask>()
                .eq(TestTask::getId, task.getId())
                .in(TestTask::getStatus, allowedStatuses)
                // 重跑需要清空上一轮的起止时间、耗时与失败原因，MyBatis-Plus 默认忽略 null 字段，这里显式 set 以保证 null 能落库
                .set(TestTask::getStartTime, task.getStartTime())
                .set(TestTask::getEndTime, task.getEndTime())
                .set(TestTask::getDurationMs, task.getDurationMs())
                .set(TestTask::getFailureReason, task.getFailureReason());
        return testTaskMapper.update(task, wrapper) > 0;
    }

    /**
     * 查询全部定时任务模板
     *
     * @return 定时任务模板列表
     */
    @Override
    public List<TestTask> findScheduledTasks() {
        return testTaskMapper.selectList(new LambdaQueryWrapper<TestTask>()
                .eq(TestTask::getTriggerSource, SourceType.SCHEDULED.getCode())
                .isNotNull(TestTask::getScheduleCron)
                .ne(TestTask::getScheduleCron, "")
                .orderByAsc(TestTask::getId));
    }

    /**
     * 初始化定时模板的下次触发时间
     *
     * @param id   任务 ID
     * @param next 下次触发时间
     * @return 写入成功返回 true
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean initNextFireTime(Long id, LocalDateTime next) {
        if (Objects.isNull(id) || Objects.isNull(next)) {
            return false;
        }
        LambdaUpdateWrapper<TestTask> wrapper = new LambdaUpdateWrapper<TestTask>()
                .set(TestTask::getNextFireTime, next)
                .eq(TestTask::getId, id)
                .isNull(TestTask::getNextFireTime);
        return testTaskMapper.update(null, wrapper) > 0;
    }

    /**
     * 原子抢占下一次触发时间
     *
     * @param id       任务 ID
     * @param expected 期望的当前触发时间
     * @param next     推进后的下一次触发时间
     * @return 抢占成功返回 true
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean claimNextFireTime(Long id, LocalDateTime expected, LocalDateTime next) {
        if (Objects.isNull(id) || Objects.isNull(expected) || Objects.isNull(next)) {
            return false;
        }
        LambdaUpdateWrapper<TestTask> wrapper = new LambdaUpdateWrapper<TestTask>()
                .set(TestTask::getNextFireTime, next)
                .eq(TestTask::getId, id)
                .eq(TestTask::getNextFireTime, expected);
        return testTaskMapper.update(null, wrapper) > 0;
    }

    /**
     * 回退定时模板的下一次触发时间
     *
     * @param id       任务 ID
     * @param expected 抢占后写入的下次触发时间
     * @param previous 回退后的下次触发时间
     * @return 回退成功返回 true
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean releaseNextFireTime(Long id, LocalDateTime expected, LocalDateTime previous) {
        if (Objects.isNull(id) || Objects.isNull(expected) || Objects.isNull(previous)) {
            return false;
        }
        LambdaUpdateWrapper<TestTask> wrapper = new LambdaUpdateWrapper<TestTask>()
                .set(TestTask::getNextFireTime, previous)
                .eq(TestTask::getId, id)
                .eq(TestTask::getNextFireTime, expected);
        return testTaskMapper.update(null, wrapper) > 0;
    }

    /**
     * 判断指定来源与分析 ID 的任务是否已存在
     *
     * @param triggerSource 触发来源
     * @param analysisId    变更分析 ID
     * @return 已存在返回 true
     */
    @Override
    public boolean existsByTriggerSourceAndAnalysisId(String triggerSource, Long analysisId) {
        if (Objects.isNull(triggerSource) || Objects.isNull(analysisId)) {
            return false;
        }
        return testTaskMapper.exists(new LambdaQueryWrapper<TestTask>()
                .eq(TestTask::getTriggerSource, triggerSource)
                .eq(TestTask::getAnalysisId, analysisId));
    }

    /**
     * 整体替换任务关联用例（差异同步）
     * <p>
     * 唯一键 uk_task_case 不含 is_delete，因此重新关联已删除用例时复活原行而不是插入。
     *
     * @param taskId  任务 ID
     * @param caseIds 目标用例 ID 列表
     * @return 最终关联数量
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int syncCaseRelations(Long taskId, List<Long> caseIds) {
        if (Objects.isNull(taskId)) {
            return 0;
        }
        Set<Long> desired = new LinkedHashSet<>();
        if (Objects.nonNull(caseIds)) {
            caseIds.stream().filter(Objects::nonNull).forEach(desired::add);
        }
        Set<Long> pending = new LinkedHashSet<>(desired);

        List<TaskCaseRelation> existing = taskCaseRelationMapper.selectAllByTaskIdIncludingDeleted(taskId);
        for (TaskCaseRelation row : existing) {
            if (!pending.remove(row.getCaseId())) {
                if (!DeletedStatus.isDeleted(row.getIsDelete())) {
                    taskCaseRelationMapper.logicallyDeleteById(row.getId());
                }
            } else if (DeletedStatus.isDeleted(row.getIsDelete())) {
                taskCaseRelationMapper.reviveById(row.getId());
            }
        }

        for (Long caseId : pending) {
            taskCaseRelationMapper.insert(TaskCaseRelation.create(taskId, caseId));
        }
        return desired.size();
    }
}
