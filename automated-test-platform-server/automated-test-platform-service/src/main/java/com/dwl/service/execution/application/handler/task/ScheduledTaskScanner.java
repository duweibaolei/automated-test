package com.dwl.service.execution.application.handler.task;

import com.dwl.common.enums.SourceType;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.entity.TaskCaseRelation;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.lifecycle.TriggerTestTaskCommand;
import com.dwl.service.execution.application.command.task.CreateTestTaskCommand;
import com.dwl.service.execution.application.handler.execution.TriggerTestTaskCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 定时任务调度器
 * <p>
 * 每 30 秒扫描 `trigger_source=scheduled` 且 `schedule_cron` 非空的任务模板，
 * 用 Spring CronExpression 判断是否到点；到点则复制模板生成新的任务实例
 * (重新取号、复制用例关系、不携带 CRON) 并立即触发执行，模板本身保持不变。
 * 触发状态落在 `test_task.next_fire_time`: 首次只初始化下一次触发时间，
 * 到点后用「旧值 + 新值」条件更新原子抢占，多实例同时扫描只有一个实例触发。
 * 抢占后触发失败不再静默丢失：已创建实例的保留实例 ID 在下一轮重试同一实例，
 * 未创建实例的回退 `next_fire_time` 让下一轮重新触发
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@Schema(description = """
        定时任务调度器
        
        每 30 秒扫描 `trigger_source=scheduled` 且 `schedule_cron` 非空的任务模板，
        用 Spring CronExpression 判断是否到点；到点则复制模板生成新的任务实例
        (重新取号、复制用例关系、不携带 CRON) 并立即触发执行，模板本身保持不变。
        触发状态落在 `test_task.next_fire_time`: 首次只初始化下一次触发时间，
        到点后用「旧值 + 新值」条件更新原子抢占，多实例同时扫描只有一个实例触发。
        抢占后触发失败不再静默丢失：已创建实例的保留实例 ID 在下一轮重试同一实例，
        未创建实例的回退 `next_fire_time` 让下一轮重新触发
        """)
public class ScheduledTaskScanner {

    private final TestTaskRepository testTaskRepository;
    private final CreateTestTaskCommandHandler createTestTaskCommandHandler;
    private final TriggerTestTaskCommandHandler triggerTestTaskCommandHandler;

    /**
     * 已创建但触发失败的实例，模板 ID -> 实例 ID；下一轮扫描优先补触发
     */
    private final Map<Long, Long> retryInstances = new ConcurrentHashMap<>();

    /**
     * 构造函数
     *
     * @param testTaskRepository            测试任务仓储
     * @param createTestTaskCommandHandler  创建任务命令处理器
     * @param triggerTestTaskCommandHandler 触发任务命令处理器
     */
    public ScheduledTaskScanner(TestTaskRepository testTaskRepository,
                                CreateTestTaskCommandHandler createTestTaskCommandHandler,
                                TriggerTestTaskCommandHandler triggerTestTaskCommandHandler) {
        this.testTaskRepository = testTaskRepository;
        this.createTestTaskCommandHandler = createTestTaskCommandHandler;
        this.triggerTestTaskCommandHandler = triggerTestTaskCommandHandler;
    }

    /**
     * 定时扫描并触发到点的任务模板
     */
    @Scheduled(fixedDelayString = "${atp.execution.schedule-scan-interval-ms:30000}")
    public void scan() {
        scanAt(LocalDateTime.now());
    }

    /**
     * 在指定时间点执行一次扫描
     * <p>
     * 首次扫描只登记下一次触发时间；同一模板在一个扫描窗口内最多触发一次，
     * 错过多个周期时只补一次，不追平历史
     *
     * @param now 当前时间
     */
    public void scanAt(LocalDateTime now) {
        List<TestTask> templates = testTaskRepository.findScheduledTasks();
        for (TestTask template : templates) {
            // 停用的模板不参与调度
            if (Boolean.FALSE.equals(template.getEnabled())) {
                continue;
            }
            Long retryInstanceId = retryInstances.get(template.getId());
            if (Objects.nonNull(retryInstanceId)) {
                retryTrigger(template.getId(), retryInstanceId);
                continue;
            }
            String cron = template.getScheduleCron();
            CronExpression expression;
            try {
                expression = CronExpression.parse(cron);
            } catch (IllegalArgumentException e) {
                log.warn("定时任务 CRON 非法，已跳过：id={}, cron={}", template.getId(), cron, e);
                continue;
            }

            LocalDateTime nextFireTime = template.getNextFireTime();
            if (Objects.isNull(nextFireTime)) {
                initNextFireTime(template.getId(), expression, now);
                continue;
            }
            if (nextFireTime.isAfter(now)) {
                continue;
            }
            LocalDateTime following = expression.next(now);
            if (Objects.isNull(following)) {
                continue;
            }
            if (!testTaskRepository.claimNextFireTime(template.getId(), nextFireTime, following)) {
                log.debug("定时任务已被其他实例抢占，跳过：id={}", template.getId());
                continue;
            }
            fireOrRelease(template, nextFireTime, following);
        }
    }

    /**
     * 初始化模板的下一次触发时间
     *
     * @param templateId 模板 ID
     * @param expression CRON 表达式
     * @param now        当前时间
     */
    private void initNextFireTime(Long templateId, CronExpression expression, LocalDateTime now) {
        LocalDateTime initial = expression.next(now);
        if (Objects.isNull(initial)) {
            return;
        }
        if (!testTaskRepository.initNextFireTime(templateId, initial)) {
            log.debug("定时任务下次触发时间已被其他实例初始化：id={}", templateId);
        }
    }

    /**
     * 触发一次或回退抢占结果
     * <p>
     * 已创建实例时保留实例 ID 供下一轮补触发，避免重复创建任务；
     * 未创建实例时回退 `next_fire_time`，使下一轮扫描重新触发本次调度
     *
     * @param template  定时任务模板
     * @param previous  抢占前的下次触发时间
     * @param following 抢占后写入的下次触发时间
     */
    private void fireOrRelease(TestTask template, LocalDateTime previous, LocalDateTime following) {
        FireResult result = fire(template);
        if (result.success()) {
            return;
        }
        if (Objects.nonNull(result.retryInstanceId())) {
            retryInstances.put(template.getId(), result.retryInstanceId());
            log.error("定时任务实例已创建但触发失败，下一轮重试同一实例：templateId={}, instanceId={}",
                    template.getId(), result.retryInstanceId());
            return;
        }
        if (!testTaskRepository.releaseNextFireTime(template.getId(), following, previous)) {
            log.error("定时任务触发失败且回退触发时间未生效：templateId={}", template.getId());
            return;
        }
        log.warn("定时任务触发失败，已回退触发时间等待下一轮重试：templateId={}", template.getId());
    }

    /**
     * 复制模板生成任务实例并触发
     *
     * @param template 定时任务模板
     * @return 触发结果
     */
    private FireResult fire(TestTask template) {
        try {
            TestTask templateWithCases = testTaskRepository.findWithCaseRelationsById(template.getId());
            if (Objects.isNull(templateWithCases)) {
                return FireResult.failed();
            }
            List<Long> caseIds = templateWithCases.getCaseRelations().stream()
                    .map(TaskCaseRelation::getCaseId)
                    .distinct()
                    .toList();
            if (caseIds.isEmpty()) {
                log.error("定时任务模板无关联用例，触发失败待下一轮重试：id={}", template.getId());
                return FireResult.failed();
            }
            Long instanceId = createTestTaskCommandHandler.handle(copyCommand(template, caseIds));
            try {
                triggerTestTaskCommandHandler.handle(TriggerTestTaskCommand.builder().taskId(instanceId).build());
                log.info("定时任务已触发：templateId={}, instanceId={}, cases={}",
                        template.getId(), instanceId, caseIds.size());
                return FireResult.succeeded();
            } catch (Exception e) {
                log.error("定时任务实例触发失败，实例保留待下一轮重试：templateId={}, instanceId={}",
                        template.getId(), instanceId, e);
                return FireResult.retry(instanceId);
            }
        } catch (Exception e) {
            log.error("定时任务触发失败：templateId={}", template.getId(), e);
            return FireResult.failed();
        }
    }

    /**
     * 复制模板生成创建命令，不携带 CRON
     *
     * @param template 定时任务模板
     * @param caseIds  用例 ID 列表
     * @return 创建任务命令
     */
    private CreateTestTaskCommand copyCommand(TestTask template, List<Long> caseIds) {
        return BeanCopyUtils.copy(template, CreateTestTaskCommand.class,
                (source, target) -> {
                    target.setTriggerSource(SourceType.SCHEDULED.getCode());
                    // 实例不携带 CRON，避免下一轮扫描把实例当成模板重复派生
                    target.setScheduleCron(null);
                    target.setCaseIds(caseIds);
                });
    }

    /**
     * 补触发已创建的实例
     *
     * @param templateId 模板 ID
     * @param instanceId 已创建的实例 ID
     */
    private void retryTrigger(Long templateId, Long instanceId) {
        try {
            triggerTestTaskCommandHandler.handle(TriggerTestTaskCommand.builder().taskId(instanceId).build());
            retryInstances.remove(templateId, instanceId);
            log.info("定时任务补触发成功：templateId={}, instanceId={}", templateId, instanceId);
        } catch (Exception e) {
            log.error("定时任务补触发失败，下一轮继续重试：templateId={}, instanceId={}",
                    templateId, instanceId, e);
        }
    }

    /**
     * 单次触发结果
     *
     * @param success         是否触发成功
     * @param retryInstanceId 已创建但触发失败的实例 ID，无实例时为 null
     */
    private record FireResult(boolean success, Long retryInstanceId) {

        /**
         * 触发成功
         *
         * @return 触发结果
         */
        private static FireResult succeeded() {
            return new FireResult(true, null);
        }

        /**
         * 触发失败且无可用实例
         *
         * @return 触发结果
         */
        private static FireResult failed() {
            return new FireResult(false, null);
        }

        /**
         * 触发失败但实例已创建，可在下一轮重试
         *
         * @param instanceId 实例 ID
         * @return 触发结果
         */
        private static FireResult retry(Long instanceId) {
            return new FireResult(false, instanceId);
        }
    }
}
