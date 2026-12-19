package com.dwl.common.constant.execution;

import com.dwl.common.enums.execution.ExecutionTaskStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 执行管控常量
 * <p>
 * 统一维护任务状态分组、编号前缀、消息契约和节点运行态固定键。
 *
 * @Author ByDWL
 */
@Schema(description = """
        执行管控常量
        
        统一维护任务与执行记录的状态分组、编号前缀和执行上下文固定键。
        """)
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
     * 数据集告警：一个用例关联了多个数据集
     */
    public static final String WARNING_MULTIPLE_DATA_SETS = "multiple_data_sets";
    /**
     * 数据集告警：用例关联的数据集不存在
     */
    public static final String WARNING_DATA_SET_MISSING = "data_set_missing";
    /**
     * 数据集告警：数据集内容不是合法 JSON
     */
    public static final String WARNING_DATA_SET_INVALID_JSON = "data_set_invalid_json";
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
     * 用例环境回退告警
     */
    public static final String WARNING_CASE_ENV_FALLBACK = "case_env_fallback";
    /**
     * 节点运行态字段：在飞任务数
     */
    public static final String RUNTIME_FIELD_IN_FLIGHT = "inFlight";
    /**
     * 节点运行态字段：最大并发
     */
    public static final String RUNTIME_FIELD_MAX_CONCURRENT = "maxConcurrent";
    /**
     * 节点运行态字段：浏览器类型
     */
    public static final String RUNTIME_FIELD_BROWSER_TYPE = "browserType";
    /**
     * 节点运行态字段：上报事件
     */
    public static final String RUNTIME_FIELD_EVENT = "event";
    /**
     * 节点运行态字段：节点上报时间
     */
    public static final String RUNTIME_FIELD_REPORTED_AT = "reportedAt";
    /**
     * 节点运行态字段：服务端受理时间
     */
    public static final String RUNTIME_FIELD_ACCEPTED_AT = "acceptedAt";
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

    private ExecutionConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
