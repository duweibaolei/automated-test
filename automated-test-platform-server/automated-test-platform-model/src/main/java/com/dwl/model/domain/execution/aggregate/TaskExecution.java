package com.dwl.model.domain.execution.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.entity.ExecutionStepResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.execution.ExecutionConstant.ACCEPTABLE_STATUSES;

/**
 * 任务执行记录聚合根
 * <p>
 * 执行管控域的聚合根，记录单条用例在任务中的执行实例
 * 包含步骤级别的详细执行结果
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("task_execution")
@Schema(description = """
        任务执行记录聚合根
        
        执行管控域的聚合根，记录单条用例在任务中的执行实例
        包含步骤级别的详细执行结果
        """)
public class TaskExecution extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务 ID
     */
    @Schema(description = "任务 ID",
            example = "1")
    private Long taskId;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID",
            example = "1")
    private Long caseId;

    /**
     * 执行节点 ID
     */
    @Schema(description = "执行节点 ID")
    private Long nodeId;

    /**
     * 重试序号
     */
    @Schema(description = "重试序号",
            example = "0")
    private Integer retryIndex;

    /**
     * 任务执行次数，同一任务重跑时递增
     */
    @Schema(description = "任务执行次数，同一任务重跑时递增",
            example = "1")
    private Integer attemptNo;

    /**
     * 状态
     */
    @Schema(description = "状态",
            example = "pending",
            implementation = ExecutionTaskStatus.class)
    private String status;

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
     * 失败步骤序号
     */
    @Schema(description = "失败步骤序号")
    private Integer failedStep;

    /**
     * 错误信息
     */
    @Schema(description = "错误信息")
    private String errorMessage;

    /**
     * 失败截图 URL
     */
    @Schema(description = "失败截图 URL")
    private String screenshotUrl;

    /**
     * 执行录像 URL
     */
    @Schema(description = "执行录像 URL")
    private String videoUrl;

    /**
     * 步骤结果列表
     */
    @Schema(description = "步骤结果列表")
    @Builder.Default
    private transient List<ExecutionStepResult> stepResults = new ArrayList<>();

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建任务执行记录
     *
     * @param taskId     任务 ID
     * @param caseId     用例 ID
     * @param nodeId     执行节点 ID
     * @param retryIndex 重试序号
     * @return 新任务执行记录
     */
    public static TaskExecution create(Long taskId, Long caseId, Long nodeId, Integer retryIndex) {
        return TaskExecution.builder()
                .taskId(taskId).caseId(caseId).nodeId(nodeId).retryIndex(retryIndex)
                .attemptNo(1)
                .status(ExecutionTaskStatus.PENDING.getCode()).stepResults(new ArrayList<>()).build();
    }

    /**
     * 开始执行
     */
    public void start() {
        this.status = ExecutionTaskStatus.RUNNING.getCode();
        this.startTime = LocalDateTime.now();
    }

    /**
     * 标记为退避重试等待中
     * <p>
     * 状态进入 running 以便计入在飞额度，但不写开始时间；开始时间由节点回传的结果补齐，
     * 避免把退避等待时长算进执行耗时
     */
    public void scheduleRetry() {
        this.status = ExecutionTaskStatus.RUNNING.getCode();
    }

    /**
     * 通过
     */
    public void pass() {
        this.status = ExecutionTaskStatus.PASSED.getCode();
        finish();
    }

    /**
     * 失败
     *
     * @param failedStep    失败步骤
     * @param errorMessage  错误信息
     * @param screenshotUrl 截图 URL
     */
    public void fail(Integer failedStep, String errorMessage, String screenshotUrl) {
        this.status = ExecutionTaskStatus.FAILED.getCode();
        this.failedStep = failedStep;
        this.errorMessage = errorMessage;
        this.screenshotUrl = screenshotUrl;
        finish();
    }

    /**
     * 跳过
     */
    public void skip() {
        this.status = ExecutionTaskStatus.SKIPPED.getCode();
        finish();
    }

    /**
     * 错误
     *
     * @param errorMessage 错误信息
     */
    public void error(String errorMessage) {
        this.status = ExecutionTaskStatus.ERROR.getCode();
        this.errorMessage = errorMessage;
        finish();
    }

    /**
     * 取消执行
     * <p>
     * 仅 pending/running 可取消，已进入终态的记录不允许回退，避免覆盖节点已回传的结果
     */
    public void cancel() {
        if (!ACCEPTABLE_STATUSES.contains(this.status)) {
            throw new BusinessException(ErrorCode.TASK_STATUS_NOT_ALLOWED,
                    "执行记录当前状态不允许取消：" + this.status);
        }
        this.status = ExecutionTaskStatus.CANCELLED.getCode();
        finish();
    }

    /**
     * 完成执行
     */
    private void finish() {
        this.endTime = LocalDateTime.now();
        // 节点可能未回传开始时间，此时不计算耗时，避免 Duration.between 抛 NPE
        this.durationMs = Objects.isNull(this.startTime) ? null : Duration.between(this.startTime, this.endTime).toMillis();
    }

    /**
     * 添加步骤结果
     *
     * @param stepOrder    步骤序号
     * @param actionType   动作类型
     * @param assertType   断言类型
     * @param assertPassed 断言是否通过
     * @param actualValue  实际值
     * @param durationMs   耗时
     * @param errorMessage 错误信息
     * @param locatorUsed  使用的定位器
     */
    public void addStepResult(Integer stepOrder, String actionType, String assertType, Integer assertPassed,
                              String actualValue, Long durationMs, String errorMessage, String locatorUsed) {
        this.stepResults.add(ExecutionStepResult.create(this.id, stepOrder, actionType, assertType,
                assertPassed, actualValue, durationMs, errorMessage, locatorUsed));
    }

    /**
     * 获取步骤结果列表
     *
     * @return 不可变步骤结果列表
     */
    public List<ExecutionStepResult> getStepResults() {
        return Collections.unmodifiableList(this.stepResults);
    }

}