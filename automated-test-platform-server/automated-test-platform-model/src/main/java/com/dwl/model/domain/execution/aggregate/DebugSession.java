package com.dwl.model.domain.execution.aggregate;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.execution.DebugSessionStatus;
import com.dwl.common.exception.BusinessException;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;

/**
 * 单步调试会话聚合根
 * <p>
 * 执行管控域的聚合根，记录一次单步调试的生命周期；调试数据独立存储，不写入任务执行记录
 * 与执行步骤结果，且只保留当前步骤最新一张截图
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("debug_session")
@Schema(description = """
        单步调试会话聚合根
        
        执行管控域的聚合根，记录一次单步调试的生命周期；调试数据独立存储，不写入任务执行记录
        与执行步骤结果，且只保留当前步骤最新一张截图
        """)
public class DebugSession extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 当前步骤截图最大长度（字符，Base64 为 ASCII 故与字节数一致）
     */
    private static final int MAX_SCREENSHOT_LENGTH = 2 * 1024 * 1024;

    /**
     * 终态集合
     */
    private static final Set<String> TERMINAL_STATUSES = Set.of(
            DebugSessionStatus.COMPLETED.getCode(),
            DebugSessionStatus.STOPPED.getCode(),
            DebugSessionStatus.FAILED.getCode(),
            DebugSessionStatus.EXPIRED.getCode());

    /**
     * 调试会话 ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "调试会话 ID")
    private Long id;

    /**
     * 来源执行记录 ID
     */
    @Schema(description = "来源执行记录 ID")
    private Long executionId;

    /**
     * 任务 ID
     */
    @Schema(description = "任务 ID")
    private Long taskId;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID")
    private Long caseId;

    /**
     * 用例名称
     */
    @Schema(description = "用例名称")
    private String caseName;

    /**
     * 执行节点 ID
     */
    @Schema(description = "执行节点 ID")
    private Long nodeId;

    /**
     * 会话状态
     */
    @Schema(description = "会话状态",
            example = "PAUSED",
            implementation = DebugSessionStatus.class)
    private String status;

    /**
     * 当前步骤序号
     */
    @Schema(description = "当前步骤序号",
            example = "1")
    private Integer currentStepOrder;

    /**
     * 步骤总数
     */
    @Schema(description = "步骤总数",
            example = "5")
    private Integer totalSteps;

    /**
     * 当前步骤截图（Base64，仅保留最新一张）
     */
    @Schema(description = "当前步骤截图（Base64，仅保留最新一张）")
    private String currentScreenshot;

    /**
     * 最后事件时间
     */
    @Schema(description = "最后事件时间")
    private LocalDateTime lastEventAt;

    /**
     * 硬过期时间
     */
    @Schema(description = "硬过期时间")
    private LocalDateTime expiresAt;

    /**
     * 创建人
     */
    @Schema(description = "创建人")
    private Long createdBy;

    /**
     * 更新时间
     */

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建调试会话
     * <p>
     * 会话以 CREATED 起步，尚未开始执行；硬过期时间由调用方给定，为空时由看门狗按默认上限兜底
     *
     * @param executionId 来源执行记录 ID
     * @param taskId      任务 ID
     * @param caseId      用例 ID
     * @param caseName    用例名称
     * @param nodeId      执行节点 ID
     * @param totalSteps  步骤总数
     * @param expiresAt   硬过期时间
     * @param createdBy   创建人
     * @return 新建的调试会话
     */
    public static DebugSession create(Long executionId, Long taskId, Long caseId, String caseName,
                                      Long nodeId, Integer totalSteps, LocalDateTime expiresAt,
                                      Long createdBy) {
        if (Objects.isNull(executionId)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "来源执行记录ID不能为空");
        }
        if (Objects.isNull(caseId)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用例ID不能为空");
        }
        if (Objects.isNull(nodeId)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "执行节点ID不能为空");
        }
        if (Objects.nonNull(totalSteps) && totalSteps < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "步骤总数不能为负数");
        }
        return DebugSession.builder()
                .executionId(executionId)
                .taskId(taskId)
                .caseId(caseId)
                .caseName(caseName)
                .nodeId(nodeId)
                .status(DebugSessionStatus.CREATED.getCode())
                .currentStepOrder(0)
                .totalSteps(Objects.isNull(totalSteps) ? 0 : totalSteps)
                .expiresAt(expiresAt)
                .createdBy(createdBy)
                .build();
    }

    /**
     * 截图超限时置空
     *
     * @param screenshotBase64 截图（Base64）
     * @return 未超限的截图或 null
     */
    private static String truncateScreenshot(String screenshotBase64) {
        if (Objects.isNull(screenshotBase64) || screenshotBase64.length() <= MAX_SCREENSHOT_LENGTH) {
            return screenshotBase64;
        }
        return null;
    }

    /**
     * 开始执行
     * <p>
     * CREATED → RUNNING，并刷新最后事件时间
     */
    public void start() {
        requireStatus("开始执行", DebugSessionStatus.CREATED);
        this.status = DebugSessionStatus.RUNNING.getCode();
        this.lastEventAt = LocalDateTime.now();
    }

    /**
     * 执行完一步后暂停
     * <p>
     * RUNNING → PAUSED，更新当前步骤序号与截图；截图超过 2MB 时置空但保留步骤序号，
     * 避免超大截图拖垮存储与传输
     *
     * @param stepOrder        当前步骤序号
     * @param screenshotBase64 当前步骤截图（Base64）
     */
    public void pauseAt(int stepOrder, String screenshotBase64) {
        requireStatus("暂停", DebugSessionStatus.RUNNING);
        if (stepOrder < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "当前步骤序号不能为负数");
        }
        this.status = DebugSessionStatus.PAUSED.getCode();
        this.currentStepOrder = stepOrder;
        this.currentScreenshot = truncateScreenshot(screenshotBase64);
        this.lastEventAt = LocalDateTime.now();
    }

    /**
     * 恢复执行
     * <p>
     * PAUSED → RUNNING，并刷新最后事件时间
     */
    public void resume() {
        requireStatus("恢复执行", DebugSessionStatus.PAUSED);
        this.status = DebugSessionStatus.RUNNING.getCode();
        this.lastEventAt = LocalDateTime.now();
    }

    /**
     * 完成调试
     * <p>
     * 仅 RUNNING / PAUSED → COMPLETED
     */
    public void complete() {
        requireStatus("完成", DebugSessionStatus.RUNNING, DebugSessionStatus.PAUSED);
        this.status = DebugSessionStatus.COMPLETED.getCode();
    }

    /**
     * 调试失败
     * <p>
     * CREATED / RUNNING / PAUSED → FAILED；CREATED 用于调试指令投递失败；
     * 表结构未保留失败原因列，原因由调用方记录日志
     */
    public void fail() {
        fail(null);
    }

    /**
     * 调试失败
     *
     * @param reason 失败原因，仅用于调用方日志，不落库
     */
    public void fail(String reason) {
        requireStatus("失败", DebugSessionStatus.CREATED, DebugSessionStatus.RUNNING,
                DebugSessionStatus.PAUSED);
        this.status = DebugSessionStatus.FAILED.getCode();
    }

    /**
     * 停止调试
     */
    public void stop() {
        requireStatus("停止", DebugSessionStatus.CREATED, DebugSessionStatus.RUNNING,
                DebugSessionStatus.PAUSED);
        this.status = DebugSessionStatus.STOPPED.getCode();
    }

    /**
     * 会话过期
     * <p>
     * 非终态 → EXPIRED，终态不可再过期
     */
    public void expire() {
        if (isTerminal()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "终态调试会话不能置为过期");
        }
        this.status = DebugSessionStatus.EXPIRED.getCode();
    }

    /**
     * 判断是否终态
     *
     * @return 终态返回 true
     */
    public boolean isTerminal() {
        return TERMINAL_STATUSES.contains(this.status);
    }

    /**
     * 判断暂停是否空闲超时
     * <p>
     * 仅 PAUSED 且最后事件时间早于 now-seconds 时判定超时
     *
     * @param now     当前时间
     * @param seconds 空闲阈值秒数
     * @return 超时返回 true
     */
    public boolean isIdleTimeout(LocalDateTime now, int seconds) {
        return Objects.nonNull(now) && DebugSessionStatus.PAUSED.getCode().equals(this.status)
                && Objects.nonNull(this.lastEventAt) && this.lastEventAt.isBefore(now.minusSeconds(seconds));
    }

    /**
     * 判断运行中是否失联
     * <p>
     * 仅 RUNNING 且最后事件时间早于 now-seconds 时判定失联；该判定只发生在后端，
     * 不依赖节点自报
     *
     * @param now     当前时间
     * @param seconds 失联阈值秒数
     * @return 失联返回 true
     */
    public boolean isLost(LocalDateTime now, int seconds) {
        return Objects.nonNull(now) && DebugSessionStatus.RUNNING.getCode().equals(this.status)
                && Objects.nonNull(this.lastEventAt) && this.lastEventAt.isBefore(now.minusSeconds(seconds));
    }

    /**
     * 判断是否超过硬过期时间
     *
     * @param now 当前时间
     * @return 已超过硬过期时间返回 true
     */
    public boolean isHardExpired(LocalDateTime now) {
        return Objects.nonNull(now) && Objects.nonNull(this.expiresAt) && now.isAfter(this.expiresAt);
    }

    /**
     * 校验当前状态是否允许指定操作
     *
     * @param action        操作名称
     * @param allowedStates 允许的状态
     */
    private void requireStatus(String action, DebugSessionStatus... allowedStates) {
        for (DebugSessionStatus allowed : allowedStates) {
            if (allowed.getCode().equals(this.status)) {
                return;
            }
        }
        throw new BusinessException(ErrorCode.BAD_REQUEST,
                "调试会话状态 " + this.status + " 不允许" + action);
    }
}
