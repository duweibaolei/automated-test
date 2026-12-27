package com.dwl.dao.quality.infrastructure.acl.source;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.dao.execution.mapper.execution.TaskExecutionMapper;
import com.dwl.dao.execution.mapper.task.TestTaskMapper;
import com.dwl.dao.quality.mapper.DefectRecordMapper;
import com.dwl.dao.system.mapper.environment.EnvironmentMapper;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.support.ExecutionAttemptSupport;
import com.dwl.model.domain.quality.aggregate.DefectRecord;
import com.dwl.model.domain.quality.port.DailyQualitySnapshot;
import com.dwl.model.domain.system.aggregate.Environment;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.dwl.common.constant.execution.ExecutionConstant.*;
import static com.dwl.common.constant.quality.QualityConstant.UNKNOWN_BROWSER_TYPE;
import static com.dwl.common.constant.quality.QualityConstant.UNSPECIFIED_ENV_ID;

/**
 * 质量日统计数据源读取器
 * <p>
 * 按任务结束时间归日加载任务与执行记录，按环境与浏览器维度拆分并统计用例来源。
 *
 * @Author ByDWL
 */
@Repository
@RequiredArgsConstructor
public class DailyQualityStatisticsReader {

    /** 协作依赖：{@link TestTaskMapper} */
    private final TestTaskMapper testTaskMapper;
    /** 协作依赖：{@link TaskExecutionMapper} */
    private final TaskExecutionMapper taskExecutionMapper;
    /** 协作依赖：{@link TestCaseMapper} */
    private final TestCaseMapper testCaseMapper;
    /** 协作依赖：{@link EnvironmentMapper} */
    private final EnvironmentMapper environmentMapper;
    /** 协作依赖：{@link DefectRecordMapper} */
    private final DefectRecordMapper defectRecordMapper;

    /**
     * 按任务结束时间归日加载质量日统计快照，按环境与浏览器维度拆分
     * <p>
     * 缺陷没有环境/浏览器维度，统一落在 env_id=0、browser_type='unknown' 的全局桶，避免跨维度重复计数。
     *
     * @param statDate 统计日期
     * @return 各维度的质量日统计快照
     */
    public List<DailyQualitySnapshot> loadDailyStatistics(LocalDate statDate) {
        LocalDateTime dayStart = statDate.atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1);
        TaskScope scope = loadTaskScope(dayStart, dayEnd);
        List<TaskExecution> executions = scope.dimensions().isEmpty() ? List.of()
                : taskExecutionMapper.selectList(new LambdaQueryWrapper<TaskExecution>()
                .in(TaskExecution::getTaskId, scope.dimensions().keySet())
                .in(TaskExecution::getStatus, TERMINAL_EXECUTION_STATUSES));
        // 仅统计任务当前执行次数的执行记录，重跑历史轮次不重复计入日统计
        Map<DimensionKey, List<TaskExecution>> executionsByDimension = executions.stream()
                .filter(execution -> scope.dimensions().containsKey(execution.getTaskId()))
                .filter(execution -> Objects.equals(execution.getAttemptNo(),
                        scope.attempts().get(execution.getTaskId())))
                .collect(Collectors.groupingBy(execution -> scope.dimensions().get(execution.getTaskId())));
        Map<Long, TestCase> caseMap = loadCases(executions);
        Map<Long, String> envNames = loadEnvironmentNames(executionsByDimension.keySet());
        int newDefects = (int) countDefects(new LambdaQueryWrapper<DefectRecord>()
                .ge(DefectRecord::getCreatedAt, dayStart)
                .lt(DefectRecord::getCreatedAt, dayEnd));
        int resolvedDefects = (int) countDefects(new LambdaQueryWrapper<DefectRecord>()
                .ge(DefectRecord::getResolvedAt, dayStart)
                .lt(DefectRecord::getResolvedAt, dayEnd));
        return buildSnapshots(statDate, executionsByDimension, caseMap, envNames, newDefects, resolvedDefects);
    }

    /**
     * 加载当天结束的任务及统计维度与执行次数
     *
     * @param dayStart 当天开始时间
     * @param dayEnd   次日开始时间
     * @return 任务维度与执行次数映射
     */
    private TaskScope loadTaskScope(LocalDateTime dayStart, LocalDateTime dayEnd) {
        List<TestTask> tasks = testTaskMapper.selectList(new LambdaQueryWrapper<TestTask>()
                .in(TestTask::getStatus, TERMINAL_TASK_STATUSES)
                .ge(TestTask::getEndTime, dayStart)
                .lt(TestTask::getEndTime, dayEnd));
        Map<Long, DimensionKey> taskDimensions = new HashMap<>();
        Map<Long, Integer> taskAttempts = new HashMap<>();
        for (TestTask task : tasks) {
            if (Objects.nonNull(task.getId())) {
                taskDimensions.put(task.getId(), dimensionOf(task));
                taskAttempts.put(task.getId(), ExecutionAttemptSupport.attemptOf(task));
            }
        }
        return new TaskScope(taskDimensions, taskAttempts);
    }

    /**
     * 组装各维度质量日统计快照
     *
     * @param statDate             统计日期
     * @param executionsByDimension 按维度分组的执行记录
     * @param caseMap              用例映射
     * @param envNames             环境名称映射
     * @param newDefects           新增缺陷数
     * @param resolvedDefects      已解决缺陷数
     * @return 质量日统计快照列表
     */
    private List<DailyQualitySnapshot> buildSnapshots(LocalDate statDate,
                                                      Map<DimensionKey, List<TaskExecution>> executionsByDimension,
                                                      Map<Long, TestCase> caseMap,
                                                      Map<Long, String> envNames, int newDefects,
                                                      int resolvedDefects) {
        DimensionKey unspecified = new DimensionKey(UNSPECIFIED_ENV_ID, UNKNOWN_BROWSER_TYPE);
        List<DailyQualitySnapshot> snapshots = new ArrayList<>();
        boolean containsUnspecified = false;
        for (Map.Entry<DimensionKey, List<TaskExecution>> entry : executionsByDimension.entrySet()) {
            DimensionKey dimension = entry.getKey();
            boolean isUnspecified = dimension.equals(unspecified);
            containsUnspecified |= isUnspecified;
            snapshots.add(buildSnapshot(statDate, dimension, entry.getValue(), caseMap, envNames,
                    isUnspecified ? newDefects : 0, isUnspecified ? resolvedDefects : 0));
        }
        if (!containsUnspecified && (newDefects > 0 || resolvedDefects > 0)) {
            snapshots.add(buildSnapshot(statDate, unspecified, List.of(), caseMap, envNames,
                    newDefects, resolvedDefects));
        }
        snapshots.sort(Comparator.comparing(DailyQualitySnapshot::envId)
                .thenComparing(DailyQualitySnapshot::browserType));
        return snapshots;
    }

    /**
     * 当天任务维度与执行次数
     *
     * @param dimensions 任务 ID 到维度的映射
     * @param attempts   任务 ID 到执行次数的映射
     */
    private record TaskScope(Map<Long, DimensionKey> dimensions, Map<Long, Integer> attempts) {
    }

    /**
     * 解析任务的统计维度
     *
     * @param task 任务
     * @return 环境与浏览器维度，空环境归入 0，空浏览器归入 unknown
     */
    private DimensionKey dimensionOf(TestTask task) {
        long envId = Objects.isNull(task.getEnvId()) ? UNSPECIFIED_ENV_ID : task.getEnvId();
        String browserType = Objects.isNull(task.getBrowserType()) || task.getBrowserType().isBlank()
                ? UNKNOWN_BROWSER_TYPE : task.getBrowserType();
        return new DimensionKey(envId, browserType);
    }

    /**
     * 批量加载执行记录关联的用例
     *
     * @param executions 执行记录
     * @return 用例 ID 到用例的映射
     */
    private Map<Long, TestCase> loadCases(List<TaskExecution> executions) {
        List<Long> caseIds = executions.stream().map(TaskExecution::getCaseId)
                .filter(Objects::nonNull).distinct().toList();
        if (caseIds.isEmpty()) {
            return Map.of();
        }
        return testCaseMapper.selectList(new LambdaQueryWrapper<TestCase>()
                        .in(TestCase::getId, caseIds)).stream()
                .collect(Collectors.toMap(TestCase::getId, Function.identity(),
                        (existing, ignored) -> existing));
    }

    /**
     * 批量加载环境名称
     *
     * @param dimensions 统计维度集合
     * @return 环境 ID 到名称的映射，未指定环境不在其中
     */
    private Map<Long, String> loadEnvironmentNames(Collection<DimensionKey> dimensions) {
        List<Long> envIds = dimensions.stream()
                .map(DimensionKey::envId)
                .filter(envId -> Objects.nonNull(envId) && envId > UNSPECIFIED_ENV_ID)
                .distinct().toList();
        if (envIds.isEmpty()) {
            return Map.of();
        }
        return environmentMapper.selectList(new LambdaQueryWrapper<Environment>()
                        .in(Environment::getId, envIds)).stream()
                .filter(environment -> Objects.nonNull(environment.getEnvName()))
                .collect(Collectors.toMap(Environment::getId, Environment::getEnvName,
                        (existing, ignored) -> existing));
    }

    /**
     * 组装单维度质量日统计快照
     *
     * @param statDate        统计日期
     * @param dimension       统计维度
     * @param executions      该维度的执行记录
     * @param caseMap         用例映射
     * @param envNames        环境名称映射
     * @param newDefects      新增缺陷数
     * @param resolvedDefects 解决缺陷数
     * @return 质量日统计快照
     */
    private DailyQualitySnapshot buildSnapshot(LocalDate statDate, DimensionKey dimension,
                                               List<TaskExecution> executions, Map<Long, TestCase> caseMap,
                                               Map<Long, String> envNames, int newDefects, int resolvedDefects) {
        int totalExecuted = executions.size();
        int totalPassed = (int) executions.stream()
                .filter(item -> ExecutionTaskStatus.PASSED.getCode().equals(item.getStatus()))
                .count();
        int totalFailed = (int) executions.stream()
                .filter(item -> FAILED_EXECUTION_STATUSES.contains(item.getStatus()))
                .count();
        Set<Long> caseIds = executions.stream().map(TaskExecution::getCaseId)
                .filter(Objects::nonNull).collect(Collectors.toSet());

        Map<String, Long> sourceCounts = new HashMap<>();
        for (Long caseId : caseIds) {
            TestCase testCase = caseMap.get(caseId);
            if (Objects.nonNull(testCase) && Objects.nonNull(testCase.getSource())) {
                sourceCounts.merge(testCase.getSource(), 1L, Long::sum);
            }
        }
        return new DailyQualitySnapshot(statDate, dimension.envId(),
                dimension.envId() == UNSPECIFIED_ENV_ID ? null : envNames.get(dimension.envId()),
                dimension.browserType(), caseIds.size(), totalExecuted, totalPassed, totalFailed,
                sourceCounts.getOrDefault(SourceType.AUTO.getCode(), 0L).intValue(),
                // 外部导入用例由人工提供，与手动用例合并计入，保持三桶统计总数一致
                sourceCounts.getOrDefault(SourceType.MANUAL.getCode(), 0L).intValue()
                        + sourceCounts.getOrDefault(SourceType.IMPORTED.getCode(), 0L).intValue(),
                sourceCounts.getOrDefault(SourceType.HYBRID.getCode(), 0L).intValue(),
                newDefects, resolvedDefects);
    }

    /**
     * 统计缺陷数量
     *
     * @param wrapper 缺陷查询条件
     * @return 缺陷数量
     */
    private long countDefects(LambdaQueryWrapper<DefectRecord> wrapper) {
        Long count = defectRecordMapper.selectCount(wrapper);
        return Objects.isNull(count) ? 0L : count;
    }

    /**
     * 质量日统计维度键
     *
     * @param envId       执行环境 ID
     * @param browserType 浏览器类型
     */
    private record DimensionKey(Long envId, String browserType) {
    }
}