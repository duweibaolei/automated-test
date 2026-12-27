package com.dwl.common.constant.execution;

import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.execution.DebugSessionStatus;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.common.enums.execution.artifact.ArtifactFileType;
import com.dwl.common.enums.execution.artifact.ArtifactKind;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 执行管控常量
 * <p>
 * 统一维护任务状态分组、编号前缀、消息契约、节点运行态固定键、调试会话、产物存储与历史公开令牌固定值。
 *
 * @Author ByDWL
 */
public final class ExecutionConstant {

    /**
     * 测试任务编号前缀
     */
    public static final String TASK_NO_PREFIX = "TK-";
    /**
     * 内置基础 URL 变量键
     */
    public static final String BASE_URL_KEY = "baseUrl";
    /**
     * 允许受理结果的执行记录状态
     */
    public static final List<String> ACCEPTABLE_STATUSES = List.of(
            ExecutionTaskStatus.PENDING.getCode(), ExecutionTaskStatus.RUNNING.getCode());
    /**
     * 超时回收写入的固定错误信息
     * <p>
     * 迟到的真实终态结果只允许覆盖携带该信息的错误记录，非超时错误不得被覆盖
     */
    public static final String TIMEOUT_RECOVERY_ERROR_MESSAGE = "执行结果超时未回传，已自动回收";
    /**
     * 任务终态
     */
    public static final List<String> TERMINAL_TASK_STATUSES = List.of(
            ExecutionTaskStatus.COMPLETED.getCode(), ExecutionTaskStatus.FAILED.getCode());
    /**
     * 执行记录终态
     */
    public static final List<String> TERMINAL_EXECUTION_STATUSES = List.of(
            ExecutionTaskStatus.PASSED.getCode(), ExecutionTaskStatus.FAILED.getCode(),
            ExecutionTaskStatus.ERROR.getCode(), ExecutionTaskStatus.SKIPPED.getCode());
    /**
     * 失败执行状态
     */
    public static final List<String> FAILED_EXECUTION_STATUSES = List.of(
            ExecutionTaskStatus.FAILED.getCode(), ExecutionTaskStatus.ERROR.getCode());
    /**
     * 单行弹性伸缩配置的固定主键
     */
    public static final Long SCALING_CONFIG_SINGLETON_ID = 1L;
    /**
     * 弹性伸缩最大实例数上限
     */
    public static final int MAX_INSTANCES_LIMIT = 100;
    /**
     * 当前执行指令消息契约版本
     */
    public static final int CURRENT_SCHEMA_VERSION = 2;
    /**
     * 任务状态并发冲突提示
     */
    public static final String TASK_STATUS_CONFLICT_MESSAGE = "任务状态已被其他请求变更，请刷新后重试";
    /**
     * 任务编号生成冲突提示
     */
    public static final String TASK_NO_CONFLICT_MESSAGE = "任务编号生成冲突，请重试";
    /**
     * 任务取消原因
     */
    public static final String TASK_CANCEL_REASON = "任务已取消";
    /**
     * 任务关联用例缺失提示前缀
     */
    public static final String TASK_CASE_MISSING_MESSAGE_PREFIX = "任务关联的用例不存在或已删除：";
    /**
     * 任务与用例均未配置执行环境提示
     */
    public static final String TASK_ENV_NOT_CONFIGURED_MESSAGE = "任务与用例均未配置执行环境";
    /**
     * 用例执行环境缺失提示前缀
     */
    public static final String CASE_ENV_MISSING_MESSAGE_PREFIX = "执行环境不存在或已删除，用例：";
    /**
     * 用例执行环境停用提示前缀
     */
    public static final String CASE_ENV_DISABLED_MESSAGE_PREFIX = "执行环境已禁用，用例：";
    /**
     * 用例执行环境缺少基础 URL 提示前缀
     */
    public static final String CASE_ENV_BASE_URL_MISSING_MESSAGE_PREFIX = "执行环境缺少基础 URL，用例：";
    /**
     * 无可用执行节点日志模板
     */
    public static final String NO_AVAILABLE_NODE_LOG = "无可用执行节点，执行记录保持待执行：taskId={}，remaining={}";
    /**
     * 调试会话不存在提示
     */
    public static final String DEBUG_SESSION_NOT_FOUND_MESSAGE = "调试会话不存在";
    /**
     * 变更分析自动任务名称前缀
     */
    public static final String AUTO_ANALYSIS_TASK_NAME_PREFIX = "变更分析自动任务-";
    /**
     * 变更分析回归任务名称前缀
     */
    public static final String AUTO_REGRESSION_TASK_NAME_PREFIX = "变更分析回归任务-";
    /**
     * 执行产物内容为空提示
     */
    public static final String ARTIFACT_CONTENT_EMPTY_MESSAGE = "产物内容为空";
    /**
     * 任务允许的触发来源
     */
    public static final Set<String> TASK_TRIGGER_SOURCES = Set.of(
            SourceType.AUTO.getCode(), SourceType.MANUAL.getCode(), SourceType.SCHEDULED.getCode());
    /**
     * 可取消的任务状态
     */
    public static final Set<String> TASK_CANCELLABLE_STATUSES = Set.of(
            ExecutionTaskStatus.PENDING.getCode(),
            ExecutionTaskStatus.RUNNING.getCode(),
            ExecutionTaskStatus.PAUSED.getCode());
    /**
     * 可重跑的任务状态
     */
    public static final Set<String> TASK_RERUNNABLE_STATUSES = Set.of(
            ExecutionTaskStatus.COMPLETED.getCode(),
            ExecutionTaskStatus.FAILED.getCode());
    /**
     * 调试会话当前步骤截图最大长度（字符，Base64 为 ASCII 故与字节数一致）
     */
    public static final int DEBUG_MAX_SCREENSHOT_LENGTH = 2 * 1024 * 1024;
    /**
     * 调试会话终态集合
     */
    public static final Set<String> DEBUG_SESSION_TERMINAL_STATUSES = Set.of(
            DebugSessionStatus.COMPLETED.getCode(),
            DebugSessionStatus.STOPPED.getCode(),
            DebugSessionStatus.FAILED.getCode(),
            DebugSessionStatus.EXPIRED.getCode());
    /**
     * 调试会话暂停无操作超时秒数
     */
    public static final int DEBUG_PAUSED_TIMEOUT_SECONDS = 120;
    /**
     * 调试会话运行失联超时秒数
     */
    public static final int DEBUG_LOST_TIMEOUT_SECONDS = 90;
    /**
     * 调试会话硬上限分钟数
     */
    public static final int DEBUG_HARD_TIMEOUT_MINUTES = 30;
    /**
     * 调试指令的重试序号固定为首次
     */
    public static final int DEBUG_RETRY_INDEX = 0;
    /**
     * 执行日志默认返回条数
     */
    public static final int EXECUTION_LOG_DEFAULT_LIMIT = 200;
    /**
     * 执行日志单次最大返回条数
     */
    public static final int EXECUTION_LOG_MAX_LIMIT = 1000;
    /**
     * 执行节点负载百分比上限
     */
    public static final int NODE_MAX_LOAD_PERCENT = 100;
    /**
     * 心跳并发滞后告警阈值：数据库在飞数 - 心跳上报 inFlight 超过该值即告警
     */
    public static final int IN_FLIGHT_LAG_ALERT_THRESHOLD = 1;
    /**
     * 执行产物类型到允许扩展名的映射
     */
    public static final Map<String, Set<String>> ARTIFACT_KIND_EXTENSIONS = Map.of(
            ArtifactKind.SCREENSHOT.getCode(),
            Arrays.stream(ArtifactFileType.values())
                    .filter(type -> type.getArtifactKind() == ArtifactKind.SCREENSHOT)
                    .map(ArtifactFileType::getCode)
                    .collect(Collectors.toUnmodifiableSet()),
            ArtifactKind.VIDEO.getCode(),
            Arrays.stream(ArtifactFileType.values())
                    .filter(type -> type.getArtifactKind() == ArtifactKind.VIDEO)
                    .map(ArtifactFileType::getCode)
                    .collect(Collectors.toUnmodifiableSet()));
    /**
     * 执行产物扩展名到内容类型的映射
     */
    public static final Map<String, String> ARTIFACT_CONTENT_TYPES = Arrays.stream(ArtifactFileType.values())
            .collect(Collectors.toUnmodifiableMap(ArtifactFileType::getCode, ArtifactFileType::getContentType));
    /**
     * 执行产物默认内容类型
     */
    public static final String ARTIFACT_DEFAULT_CONTENT_TYPE = "application/octet-stream";
    /**
     * 执行结果失败摘要最大长度，与失败记录字段长度一致
     */
    public static final int EXECUTION_ERROR_SUMMARY_MAX_LENGTH = 1000;
    /**
     * 执行结果截图/录像 URL 最大长度，与任务执行记录列长度一致
     */
    public static final int EXECUTION_RESULT_URL_MAX_LENGTH = 512;
    /**
     * 执行步骤动作类型最大长度，与步骤结果列长度一致
     */
    public static final int EXECUTION_STEP_ACTION_TYPE_MAX_LENGTH = 32;
    /**
     * 执行步骤断言类型最大长度，与步骤结果列长度一致
     */
    public static final int EXECUTION_STEP_ASSERT_TYPE_MAX_LENGTH = 32;
    /**
     * 执行步骤实际值最大长度，与步骤结果列长度一致
     */
    public static final int EXECUTION_STEP_ACTUAL_VALUE_MAX_LENGTH = 512;
    /**
     * 执行步骤错误信息最大长度，与步骤结果列长度一致
     */
    public static final int EXECUTION_STEP_ERROR_MESSAGE_MAX_LENGTH = 512;
    /**
     * 执行步骤定位描述最大长度，与步骤结果列长度一致
     */
    public static final int EXECUTION_STEP_LOCATOR_USED_MAX_LENGTH = 600;
    /**
     * 产物存储键白名单：UUID + 允许的扩展名
     */
    public static final String ARTIFACT_STORAGE_KEY_REGEX = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}"
            + "-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.(png|jpg|jpeg|webp|mp4|webm)$";
    /**
     * 历史公开的节点上传令牌默认值
     * <p>
     * 仅用于拒绝该取值，不得再作为未配置时的兜底
     */
    public static final String LEGACY_PUBLIC_NODE_TOKEN = "atp-exec-node-dev";

    private ExecutionConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}