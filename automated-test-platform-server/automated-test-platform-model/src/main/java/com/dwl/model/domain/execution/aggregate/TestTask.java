package com.dwl.model.domain.execution.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.execution.BrowserType;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.entity.TaskCaseRelation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 测试任务聚合根
 * <p>
 * 执行管控域的核心聚合根，封装测试任务的业务规则
 * 业务规则：任务状态机、用例关联去重、并发控制、幂等触发
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("test_task")
@Schema(description = """
        测试任务聚合根
        
        执行管控域的核心聚合根，封装测试任务的业务规则
        业务规则：任务状态机、用例关联去重、并发控制、幂等触发
        """)
public class TestTask extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 任务允许的触发来源
     */
    private static final Set<String> TRIGGER_SOURCES = Set.of(
            SourceType.AUTO.getCode(), SourceType.MANUAL.getCode(), SourceType.SCHEDULED.getCode());

    /**
     * 可取消的任务状态
     */
    private static final Set<String> CANCELLABLE_STATUSES = Set.of(
            ExecutionTaskStatus.PENDING.getCode(),
            ExecutionTaskStatus.RUNNING.getCode(),
            ExecutionTaskStatus.PAUSED.getCode());

    /**
     * 可重跑的任务状态
     */
    private static final Set<String> RERUNNABLE_STATUSES = Set.of(
            ExecutionTaskStatus.COMPLETED.getCode(),
            ExecutionTaskStatus.FAILED.getCode());

    /**
     * 任务编号
     */
    @Schema(description = "任务编号",
            example = "TK-0001")
    private String taskNo;

    /**
     * 任务名称
     */
    @Schema(description = "任务名称",
            example = "登录模块回归测试")
    private String taskName;

    /**
     * 触发来源
     */
    @Schema(description = "触发来源",
            example = "auto",
            implementation = SourceType.class)
    private String triggerSource;

    /**
     * 手动触发用户 ID
     */
    @Schema(description = "手动触发用户 ID")
    private Long triggerUserId;

    /**
     * 关联变更分析 ID
     */
    @Schema(description = "关联变更分析 ID")
    private Long analysisId;

    /**
     * 执行环境 ID
     */
    @Schema(description = "执行环境 ID")
    private Long envId;

    /**
     * 浏览器类型
     */
    @Schema(description = "浏览器类型",
            example = "chromium",
            implementation = BrowserType.class)
    private String browserType;

    /**
     * 并发数
     */
    @Schema(description = "并发数",
            example = "1")
    private Integer concurrency;

    /**
     * 失败重试次数
     */
    @Schema(description = "失败重试次数",
            example = "0")
    private Integer retryCount;

    /**
     * 定时 CRON 表达式
     */
    @Schema(description = "定时 CRON 表达式")
    private String scheduleCron;

    /**
     * 下次触发时间（定时模板）
     */
    @Schema(description = "下次触发时间（定时模板）")
    private LocalDateTime nextFireTime;

    /**
     * 是否启用：true 启用 false 停用
     */
    @Schema(description = "是否启用：true 启用 false 停用",
            example = "true")
    @Builder.Default
    private Boolean enabled = true;

    /**
     * 执行次数，同一任务每次重跑递增
     */
    @Schema(description = "执行次数，同一任务每次重跑递增",
            example = "1")
    @Builder.Default
    private Integer attemptNo = 1;

    /**
     * 状态
     */
    @Schema(description = "状态",
            example = "pending"
            ,
            implementation = ExecutionTaskStatus.class)
    private String status;

    /**
     * 执行进度
     */
    @Schema(description = "执行进度",
            example = "0")
    private Integer progress;

    /**
     * 通过数
     */
    @Schema(description = "通过数",
            example = "0")
    private Integer passCount;

    /**
     * 失败数
     */
    @Schema(description = "失败数",
            example = "0")
    private Integer failCount;

    /**
     * 跳过数
     */
    @Schema(description = "跳过数",
            example = "0")
    private Integer skipCount;

    /**
     * 总用例数
     */
    @Schema(description = "总用例数",
            example = "0")
    private Integer totalCount;

    /**
     * 开始时间
     */
    @Schema(description = "开始时间")
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @Schema(description = "结束时间")
    private LocalDateTime endTime;

    /**
     * 执行耗时
     */
    @Schema(description = "执行耗时")
    private Long durationMs;

    /**
     * 任务级失败原因
     */
    @Schema(description = "任务级失败原因",
            example = "存在失败用例")
    private String failureReason;

    /**
     * 任务与用例关联列表
     */
    @Builder.Default
    private transient List<TaskCaseRelation> caseRelations = new ArrayList<>();

    /**
     * 可取消的任务状态集合
     *
     * @return 不可变状态集合
     */
    public static Set<String> cancellableStatuses() {
        return CANCELLABLE_STATUSES;
    }

    /**
     * 可重跑的任务状态集合
     *
     * @return 不可变状态集合
     */
    public static Set<String> rerunnableStatuses() {
        return RERUNNABLE_STATUSES;
    }

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建测试任务
     *
     * @param taskNo        任务编号
     * @param taskName      任务名称，可为 null
     * @param triggerSource 触发来源
     * @param triggerUserId 手动触发用户 ID
     * @param analysisId    关联变更分析 ID
     * @param envId         执行环境 ID
     * @param browserType   浏览器类型
     * @param concurrency   并发数
     * @param retryCount    失败重试次数
     * @param scheduleCron  定时 CRON 表达式
     * @return 新测试任务
     */
    public static TestTask create(String taskNo, String taskName, String triggerSource, Long triggerUserId,
                                  Long analysisId, Long envId, String browserType, Integer concurrency,
                                  Integer retryCount, String scheduleCron) {
        if (Objects.isNull(taskName) || taskName.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "任务名称不能为空");
        }
        String source = Objects.isNull(triggerSource) ? SourceType.MANUAL.getCode() : triggerSource;
        if (!TRIGGER_SOURCES.contains(source)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "任务触发来源不合法：" + source);
        }
        String browser = Objects.isNull(browserType) ? BrowserType.CHROMIUM.getCode() : browserType;
        if (!BrowserType.exists(browser)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "浏览器类型不合法：" + browser);
        }
        int concurrencyValue = Objects.isNull(concurrency) ? 1 : concurrency;
        if (concurrencyValue < 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "并发数必须大于 0");
        }
        int retryValue = Objects.isNull(retryCount) ? 0 : retryCount;
        if (retryValue < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "失败重试次数不能为负数");
        }
        return TestTask.builder()
                .taskNo(taskNo).taskName(taskName).triggerSource(source).triggerUserId(triggerUserId)
                .analysisId(analysisId).envId(envId).browserType(browser).concurrency(concurrencyValue)
                .retryCount(retryValue).scheduleCron(scheduleCron).attemptNo(1)
                .status(ExecutionTaskStatus.PENDING.getCode()).progress(0)
                .passCount(0).failCount(0).skipCount(0).totalCount(0).caseRelations(new ArrayList<>())
                .build();
    }

    /**
     * 添加用例
     * <p>
     * 同一用例重复添加会被忽略，总数始终等于去重后的关联数
     *
     * @param caseId 用例 ID
     */
    public void addCase(Long caseId) {
        if (Objects.isNull(caseId)) {
            return;
        }
        boolean exists = this.caseRelations.stream()
                .anyMatch(relation -> Objects.equals(relation.getCaseId(), caseId));
        if (exists) {
            return;
        }
        this.caseRelations.add(TaskCaseRelation.create(this.id, caseId));
        this.totalCount = this.caseRelations.size();
    }

    /**
     * 整体设置任务关联的用例
     * <p>
     * 入参按首次出现顺序去重，总数同步为去重后的数量
     *
     * @param caseIds 用例 ID 列表
     */
    public void replaceCases(List<Long> caseIds) {
        Set<Long> distinct = new LinkedHashSet<>();
        if (Objects.nonNull(caseIds)) {
            for (Long caseId : caseIds) {
                if (Objects.nonNull(caseId)) {
                    distinct.add(caseId);
                }
            }
        }
        List<TaskCaseRelation> relations = new ArrayList<>();
        for (Long caseId : distinct) {
            relations.add(TaskCaseRelation.create(this.id, caseId));
        }
        this.caseRelations = relations;
        this.totalCount = relations.size();
    }

    /**
     * 部分更新任务基本信息
     * <p>
     * 仅更新非 null 字段；名称、浏览器、并发与重试次数沿用创建时的校验规则
     *
     * @param taskName    任务名称，可为 null
     * @param envId       执行环境 ID，可为 null
     * @param browserType 浏览器类型，可为 null
     * @param concurrency 并发数，可为 null
     * @param retryCount  失败重试次数，可为 null
     */
    public void updateBasicInfo(String taskName, Long envId, String browserType,
                                Integer concurrency, Integer retryCount) {
        if (Objects.nonNull(taskName)) {
            if (taskName.isBlank()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "任务名称不能为空");
            }
            this.taskName = taskName;
        }
        if (Objects.nonNull(envId)) {
            this.envId = envId;
        }
        if (Objects.nonNull(browserType)) {
            if (!BrowserType.exists(browserType)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "浏览器类型不合法：" + browserType);
            }
            this.browserType = browserType;
        }
        if (Objects.nonNull(concurrency)) {
            if (concurrency < 1) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "并发数必须大于 0");
            }
            this.concurrency = concurrency;
        }
        if (Objects.nonNull(retryCount)) {
            if (retryCount < 0) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "失败重试次数不能为负数");
            }
            this.retryCount = retryCount;
        }
    }

    /**
     * 变更定时表达式与下次触发时间
     * <p>
     * 表达式为 null 表示不修改；空串表示清空 CRON 与下次触发时间
     *
     * @param scheduleCron 定时 CRON 表达式，可为 null
     * @param nextFireTime 重算后的下次触发时间，清空时为 null
     */
    public void changeSchedule(String scheduleCron, LocalDateTime nextFireTime) {
        if (Objects.isNull(scheduleCron)) {
            return;
        }
        if (scheduleCron.isBlank()) {
            this.scheduleCron = null;
            this.nextFireTime = null;
            return;
        }
        this.scheduleCron = scheduleCron;
        this.nextFireTime = nextFireTime;
    }

    /**
     * 同步任务用例总数
     * <p>
     * 关联行由仓储差异同步后回写冗余计数，聚合内不重复持有关系
     *
     * @param totalCount 去重后的关联用例数
     */
    public void syncCaseTotal(int totalCount) {
        if (totalCount < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "任务用例总数不能为负数");
        }
        this.totalCount = totalCount;
    }

    /**
     * 变更启用状态
     * <p>
     * 停用的定时模板不再参与调度扫描
     *
     * @param enabled 是否启用
     */
    public void changeEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * 准备重跑
     * <p>
     * 仅 completed/failed 可重跑，其他状态抛出 3003。执行次数加一，重置状态、进度、
     * 统计计数、起止时间、耗时与任务级失败原因，回到 pending 以复用触发流程；
     * 历史执行记录与历史报告保持不变
     */
    public void prepareRerun() {
        if (!RERUNNABLE_STATUSES.contains(this.status)) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED,
                    "仅已完成或执行失败的任务可重新执行：" + this.status);
        }
        this.attemptNo = (Objects.isNull(this.attemptNo) ? 1 : this.attemptNo) + 1;
        this.status = ExecutionTaskStatus.PENDING.getCode();
        this.progress = 0;
        this.passCount = 0;
        this.failCount = 0;
        this.skipCount = 0;
        this.startTime = null;
        this.endTime = null;
        this.durationMs = null;
        this.failureReason = null;
    }

    /**
     * 开始任务
     * <p>
     * 仅 pending 可进入 running，其他状态抛出 3003
     */
    public void start() {
        assertCurrentStatus(ExecutionTaskStatus.PENDING, "开始执行");
        this.status = ExecutionTaskStatus.RUNNING.getCode();
        this.startTime = LocalDateTime.now();
    }

    /**
     * 暂停任务
     */
    public void pause() {
        assertCurrentStatus(ExecutionTaskStatus.RUNNING, "暂停");
        this.status = ExecutionTaskStatus.PAUSED.getCode();
    }

    /**
     * 恢复任务
     */
    public void resume() {
        assertCurrentStatus(ExecutionTaskStatus.PAUSED, "恢复");
        this.status = ExecutionTaskStatus.RUNNING.getCode();
    }

    /**
     * 取消任务
     * <p>
     * pending/running/paused 可取消，终态不可再变更
     */
    public void cancel() {
        if (!CANCELLABLE_STATUSES.contains(this.status)) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED,
                    "任务当前状态不允许取消：" + this.status);
        }
        this.status = ExecutionTaskStatus.CANCELLED.getCode();
        finish();
    }

    /**
     * 完成任务
     *
     * @param passCount 通过数
     * @param failCount 失败数
     * @param skipCount 跳过数
     */
    public void complete(int passCount, int failCount, int skipCount) {
        assertCurrentStatus(ExecutionTaskStatus.RUNNING, "完成");
        if (passCount < 0 || failCount < 0 || skipCount < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "任务统计数量不能为负数");
        }
        this.passCount = passCount;
        this.failCount = failCount;
        this.skipCount = skipCount;
        this.status = ExecutionTaskStatus.COMPLETED.getCode();
        this.progress = 100;
        finish();
    }

    /**
     * 任务失败
     * <p>
     * 不记录任务级原因，统计沿用当前计数
     */
    public void fail() {
        fail(Objects.isNull(this.passCount) ? 0 : this.passCount,
                Objects.isNull(this.failCount) ? 0 : this.failCount,
                Objects.isNull(this.skipCount) ? 0 : this.skipCount, null);
    }

    /**
     * 任务失败并落统计结果
     * <p>
     * 同一任务内存在失败或错误的执行记录时使用；计数与进度同步落库
     *
     * @param passCount 通过数
     * @param failCount 失败数
     * @param skipCount 跳过数
     */
    public void fail(int passCount, int failCount, int skipCount) {
        fail(passCount, failCount, skipCount, null);
    }

    /**
     * 任务失败并记录任务级原因
     *
     * @param passCount     通过数
     * @param failCount     失败数
     * @param skipCount     跳过数
     * @param failureReason 任务级失败原因，可为 null
     */
    public void fail(int passCount, int failCount, int skipCount, String failureReason) {
        assertCurrentStatus(ExecutionTaskStatus.RUNNING, "置为失败");
        if (passCount < 0 || failCount < 0 || skipCount < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "任务统计数量不能为负数");
        }
        this.passCount = passCount;
        this.failCount = failCount;
        this.skipCount = skipCount;
        this.failureReason = failureReason;
        this.status = ExecutionTaskStatus.FAILED.getCode();
        this.progress = 100;
        finish();
    }

    /**
     * 按迟到真实结果重新打开任务
     * <p>
     * 仅终态任务 (completed/failed) 可重新打开：超时回收可能把仍会回传结果的任务误判为失败，
     * 真实结果迟到后需回到 running 由进度聚合器按真实执行记录重新判定；清除结束信息，
     * 计数与进度由聚合器重算
     */
    public void reopenForLateResult() {
        if (!ExecutionTaskStatus.COMPLETED.getCode().equals(this.status)
                && !ExecutionTaskStatus.FAILED.getCode().equals(this.status)) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED,
                    "任务当前状态不允许按迟到结果重新收敛：" + this.status);
        }
        this.status = ExecutionTaskStatus.RUNNING.getCode();
        this.progress = 0;
        this.failureReason = null;
        this.endTime = null;
        this.durationMs = null;
    }

    /**
     * 更新进度
     *
     * @param progress 进度
     */
    public void updateProgress(int progress) {
        assertCurrentStatus(ExecutionTaskStatus.RUNNING, "更新进度");
        if (progress < 0 || progress > 100) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "任务进度必须在 0 到 100 之间");
        }
        this.progress = progress;
    }

    /**
     * 获取用例关联列表
     *
     * @return 不可变用例关联列表
     */
    public List<TaskCaseRelation> getCaseRelations() {
        return Collections.unmodifiableList(this.caseRelations);
    }

    /**
     * 校验当前状态并返回业务异常
     *
     * @param expected 期望的当前状态
     * @param action   操作名称
     */
    private void assertCurrentStatus(ExecutionTaskStatus expected, String action) {
        if (!expected.getCode().equals(this.status)) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED,
                    "任务当前状态不允许" + action + "：" + this.status);
        }
    }

    /**
     * 计算结束时间与耗时
     */
    private void finish() {
        this.endTime = LocalDateTime.now();
        this.durationMs = Objects.isNull(this.startTime) ? null : Duration.between(this.startTime, this.endTime).toMillis();
    }

}
