package com.dwl.common.constant.mq;

import java.time.Duration;
import java.util.List;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 消息队列常量
 * <p>
 * 统一维护领域事件、跨语言集成、执行管控与调试通道的交换机、队列、路由键、去重与重试参数及消息受信包。
 *
 * @Author ByDWL
 */
public final class MqConstant {

    /**
     * 领域事件交换机（主题模式）
     */
    public static final String DOMAIN_EVENT_EXCHANGE = "atp.domain.event.exchange";

    /**
     * 领域事件队列
     */
    public static final String DOMAIN_EVENT_QUEUE = "atp.domain.event.queue";

    /**
     * 领域事件路由键前缀
     */
    public static final String DOMAIN_EVENT_ROUTING_KEY_PREFIX = "domain.event.";

    /**
     * 领域事件路由键（通配，匹配所有领域事件）
     */
    public static final String DOMAIN_EVENT_ROUTING_KEY = DOMAIN_EVENT_ROUTING_KEY_PREFIX + "#";

    /**
     * 领域事件死信交换机（主题模式）
     */
    public static final String DOMAIN_EVENT_DLX_EXCHANGE = "atp.domain.event.dlx";

    /**
     * 领域事件死信队列（承接反序列化失败、无处理器与全部处理器失败的消息）
     */
    public static final String DOMAIN_EVENT_DEAD_LETTER_QUEUE = "atp.domain.event.dead-letter";

    /**
     * 领域事件死信路由键（通配，承接全部领域事件死信）
     */
    public static final String DOMAIN_EVENT_DEAD_LETTER_ROUTING_KEY = "domain.event.dead.#";

    /**
     * C 引擎通信交换机
     */
    public static final String C_ENGINE_EXCHANGE = "atp.integration.c-engine.exchange";

    /**
     * C 引擎任务执行指令队列（Java 发送，C 消费）
     */
    public static final String C_ENGINE_TASK_EXECUTE_QUEUE = "atp.integration.c-engine.task.execute";

    /**
     * C 引擎任务执行结果队列（C 发送，Java 消费）
     */
    public static final String C_ENGINE_TASK_RESULT_QUEUE = "atp.integration.c-engine.task.result";

    /**
     * Python AI 通信交换机
     */
    public static final String PYTHON_AI_EXCHANGE = "atp.integration.python-ai.exchange";

    /**
     * Python AI 风险评估指令队列（Java 发送，Python 消费）
     */
    public static final String PYTHON_AI_RISK_ASSESS_QUEUE = "atp.integration.python-ai.risk.assess";

    /**
     * Python AI 风险评估结果队列（Python 发送，Java 消费）
     */
    public static final String PYTHON_AI_RISK_RESULT_QUEUE = "atp.integration.python-ai.risk.result";

    /**
     * 执行节点通信交换机
     */
    public static final String EXECUTION_EXCHANGE = "atp.integration.execution.exchange";

    /**
     * 任务执行指令队列（Java 发送，执行节点消费）
     */
    public static final String EXECUTION_TASK_EXECUTE_QUEUE = "atp.integration.execution.task.execute";

    /**
     * 任务重试延迟队列名前缀（按 TTL 分级，消息到期后回到执行指令队列）
     */
    public static final String EXECUTION_TASK_RETRY_DELAY_QUEUE_PREFIX = "atp.integration.execution.task.execute.retry-delay.";

    /**
     * 任务重试延迟队列的 TTL 分级（毫秒），与指数退避取值对齐
     */
    public static final long[] EXECUTION_RETRY_DELAY_LEVELS_MS = {
            30_000L, 60_000L, 120_000L, 240_000L, 480_000L, 600_000L};

    /**
     * 重试耗尽通告路由键（投到执行域死信交换机）
     */
    public static final String EXECUTION_RETRY_EXHAUSTED_ROUTING_KEY = "execution.retry.exhausted";

    /**
     * 任务执行结果队列（执行节点发送，Java 消费）
     */
    public static final String EXECUTION_TASK_RESULT_QUEUE = "atp.integration.execution.task.result";

    /**
     * 执行结果重试延迟队列名前缀（按 TTL 分级，消息到期后回到结果队列）
     */
    public static final String EXECUTION_RESULT_RETRY_DELAY_QUEUE_PREFIX =
            "atp.integration.execution.task.result.retry-delay.";

    /**
     * 执行结果重试次数消息头，首投为 1，每次重投递增
     */
    public static final String EXECUTION_RESULT_RETRY_COUNT_HEADER = "x-result-retry-count";

    /**
     * 节点心跳队列（执行节点发送，Java 消费）
     */
    public static final String EXECUTION_NODE_HEARTBEAT_QUEUE = "atp.integration.execution.node.heartbeat";

    /**
     * 执行过程日志队列（执行节点发送，Java 消费）
     */
    public static final String EXECUTION_LOG_QUEUE = "atp.integration.execution.log";

    /**
     * 执行域死信交换机
     */
    public static final String EXECUTION_DLX_EXCHANGE = "atp.integration.execution.dlx";

    /**
     * 执行域死信队列（承接指令/结果队列的过期与溢出消息）
     */
    public static final String EXECUTION_DEAD_LETTER_QUEUE = "atp.integration.execution.dead-letter";

    /**
     * 执行域死信路由键（通配，承接执行域全部死信）
     */
    public static final String EXECUTION_DEAD_LETTER_ROUTING_KEY = "#";

    /**
     * 任务执行指令队列消息存活时间（毫秒），超时进入死信
     */
    public static final int EXECUTION_COMMAND_TTL_MS = 600_000;

    /**
     * 任务执行结果队列消息存活时间（毫秒），超时进入死信
     */
    public static final int EXECUTION_RESULT_TTL_MS = 300_000;

    /**
     * 节点心跳队列消息存活时间（毫秒），过期直接丢弃
     */
    public static final int EXECUTION_HEARTBEAT_TTL_MS = 60_000;

    /**
     * 执行域指令/结果队列最大长度，超出后最旧消息进入死信
     */
    public static final int EXECUTION_QUEUE_MAX_LENGTH = 10_000;

    /**
     * 节点心跳队列最大长度，超出后丢弃最旧消息
     */
    public static final int EXECUTION_HEARTBEAT_MAX_LENGTH = 1_000;

    /**
     * 执行过程日志队列最大长度，超出后丢弃最旧消息
     */
    public static final int EXECUTION_LOG_MAX_LENGTH = 20_000;

    /**
     * 内部事件队列
     */
    public static final String INTERNAL_EVENT_QUEUE = "atp.internal.event.queue";

    /**
     * 内部事件路由键（通配，匹配所有内部事件）
     */
    public static final String INTERNAL_EVENT_ROUTING_KEY = "internal.event.#";

    /**
     * C 引擎任务执行指令路由键
     */
    public static final String C_ENGINE_COMMAND_TASK_EXECUTE_ROUTING_KEY = "c-engine.command.task-execute";

    /**
     * C 引擎任务执行结果路由键
     */
    public static final String C_ENGINE_RESULT_TASK_EXECUTE_ROUTING_KEY = "c-engine.result.task-execute";

    /**
     * Python AI 风险评估指令路由键
     */
    public static final String PYTHON_AI_COMMAND_RISK_ASSESS_ROUTING_KEY = "python-ai.command.risk-assess";

    /**
     * Python AI 风险评估结果路由键
     */
    public static final String PYTHON_AI_RESULT_RISK_ASSESS_ROUTING_KEY = "python-ai.result.risk-assess";

    /**
     * 任务执行指令路由键
     */
    public static final String EXECUTION_COMMAND_TASK_EXECUTE_ROUTING_KEY = "execution.command.task-execute";

    /**
     * 任务取消指令路由键前缀（后缀为节点名称，与执行节点取消队列绑定一致）
     */
    public static final String EXECUTION_COMMAND_TASK_CANCEL_ROUTING_KEY_PREFIX = "execution.command.task-cancel.";

    /**
     * 任务执行结果路由键
     */
    public static final String EXECUTION_RESULT_TASK_EXECUTE_ROUTING_KEY = "execution.result.task-execute";

    /**
     * 节点心跳路由键（与执行器节点 EXEC_NODE_HEARTBEAT_ROUTING_KEY 保持一致）
     */
    public static final String EXECUTION_NODE_HEARTBEAT_ROUTING_KEY = "execution.node.heartbeat";

    /**
     * 执行过程日志路由键（与执行器节点 EXECUTION_LOG_ROUTING_KEY 保持一致）
     */
    public static final String EXECUTION_LOG_ROUTING_KEY = "execution.log";

    /**
     * 调试控制交换机
     */
    public static final String DEBUG_CONTROL_EXCHANGE = "atp.execution.debug";

    /**
     * 节点专属调试执行队列名前缀
     */
    public static final String EXECUTION_TASK_EXECUTE_NODE_QUEUE_PREFIX = "atp.execution.task.execute.node.";

    /**
     * 节点专属调试执行路由键前缀
     */
    public static final String EXECUTION_TASK_EXECUTE_NODE_ROUTING_KEY_PREFIX = "execution.task.execute.node.";

    /**
     * 调试控制队列名前缀
     */
    public static final String DEBUG_CONTROL_QUEUE_PREFIX = "atp.debug.control.";

    /**
     * 调试控制路由键前缀
     */
    public static final String DEBUG_CONTROL_ROUTING_KEY_PREFIX = "debug.control.";

    /**
     * Rabbit 监听容器工厂名称
     */
    public static final String LISTENER_CONTAINER_FACTORY = "mq_ListenerContainerFactory";
    /**
     * 领域事件消费去重键有效期
     */
    public static final Duration DOMAIN_EVENT_DEDUP_TTL = Duration.ofDays(7);
    /**
     * 领域事件处理器级去重键分隔符
     */
    public static final String DOMAIN_EVENT_HANDLER_DEDUP_SEPARATOR = ":handler:";
    /**
     * 领域事件缺失事件类型头时的告警占位名
     */
    public static final String DOMAIN_EVENT_UNKNOWN_TYPE = "<未知事件类型>";
    /**
     * 执行结果消息首投的投递序号
     */
    public static final int EXECUTION_RESULT_FIRST_ATTEMPT = 1;
    /**
     * 执行结果事件 ID 最大长度
     */
    public static final int EXECUTION_RESULT_MAX_EVENT_ID_LENGTH = 64;
    /**
     * 默认交换机（按队列名直接路由）
     */
    public static final String DEFAULT_EXCHANGE = "";
    /**
     * 消息转换器受信包
     * <p>
     * 消费端按消息头 {@code __TypeId__} 还原类型时逐包校验，且是精确包名匹配，
     * 必须逐个列出领域事件所在包；新增业务域事件包时同步补充
     */
    public static final List<String> JSON_TRUSTED_PACKAGES = List.of(
            "com.dwl.model.domain.code_analysis.event",
            "com.dwl.model.domain.execution.event",
            "com.dwl.model.domain.system.event");

    private MqConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}