package com.dwl.service.execution.application.handler.task;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.port.testcase.TestCaseInfo;
import com.dwl.model.domain.execution.port.testcase.TestCaseInfoPort;
import com.dwl.model.domain.execution.repository.TestTaskRepository;
import com.dwl.service.execution.application.command.task.UpdateTestTaskCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static com.dwl.common.constant.execution.ExecutionConstant.TASK_CASE_MISSING_MESSAGE_PREFIX;

/**
 * 更新测试任务命令处理器
 * <p>
 * 流程：加载聚合根 -> 部分更新基本信息 -> 可选重算 CRON 下次触发时间 -> 可选整体替换关联用例
 * -> 仓储保存。CRON 非法时抛 400，空串表示清空；不改动触发来源
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        更新测试任务命令处理器
        
        流程：加载聚合根 -> 部分更新基本信息 -> 可选重算 CRON 下次触发时间 -> 可选整体替换关联用例-> 仓储保存。CRON 非法时抛 400，空串表示清空；不改动触发来源
        """)
public class UpdateTestTaskCommandHandler {

    private final TestTaskRepository testTaskRepository;
    private final TestCaseInfoPort testCaseInfoPort;

    /**
     * 处理更新测试任务命令
     *
     * @param command 更新测试任务命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UpdateTestTaskCommand command) {
        // 1. 加载聚合根
        TestTask testTask = testTaskRepository.findById(command.getTaskId());
        if (Objects.isNull(testTask)) {
            throw new BusinessException(ErrorCode.TASK_NOT_FOUND);
        }

        // 2. 部分更新基本信息
        testTask.updateBasicInfo(command.getTaskName(), command.getEnvId(),
                command.getBrowserType(), command.getConcurrency(), command.getRetryCount());

        // 3. CRON 显式传入时校验并重算下次触发时间，空串表示清空
        if (Objects.nonNull(command.getScheduleCron())) {
            String cron = command.getScheduleCron().trim();
            if (cron.isEmpty()) {
                testTask.changeSchedule("", null);
            } else {
                if (!CronExpression.isValidExpression(cron)) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "定时 CRON 表达式不合法：" + cron);
                }
                LocalDateTime next = CronExpression.parse(cron).next(LocalDateTime.now());
                testTask.changeSchedule(cron, next);
            }
        }

        // 4. 关联用例显式传入时整体替换
        if (Objects.nonNull(command.getCaseIds())) {
            List<Long> caseIds = resolveCaseIds(command.getCaseIds());
            int total = testTaskRepository.syncCaseRelations(testTask.getId(), caseIds);
            testTask.syncCaseTotal(total);
        }

        testTaskRepository.save(testTask);
        log.info("测试任务已更新：id={}，taskNo={}，cron={}",
                testTask.getId(), testTask.getTaskNo(), testTask.getScheduleCron());
    }

    /**
     * 用例去重并校验存在性
     *
     * @param rawCaseIds 原始用例 ID 列表
     * @return 去重后的用例 ID 列表
     */
    private List<Long> resolveCaseIds(List<Long> rawCaseIds) {
        Set<Long> caseIds = new LinkedHashSet<>();
        rawCaseIds.stream().filter(Objects::nonNull).forEach(caseIds::add);
        if (caseIds.isEmpty()) {
            throw new BusinessException(ErrorCode.TASK_CASE_EMPTY);
        }
        Set<Long> existingIds = testCaseInfoPort.findByIds(caseIds).stream()
                .map(TestCaseInfo::id)
                .collect(Collectors.toSet());
        List<Long> missingIds = caseIds.stream().filter(id -> !existingIds.contains(id)).toList();
        if (!missingIds.isEmpty()) {
            throw new BusinessException(ErrorCode.TASK_CASE_INVALID,
                    TASK_CASE_MISSING_MESSAGE_PREFIX + missingIds);
        }
        return new ArrayList<>(caseIds);
    }
}
