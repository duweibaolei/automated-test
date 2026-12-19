package com.dwl.mq.config;


import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.dwl.common.constant.mq.MqConstant.*;

/**
 * RabbitMQ 配置类
 * <p>
 * 定义交换机 队列 绑定关系和消息转换器
 * </p>
 * <p>
 * 三大通信场景：
 * <ul>
 *     <li>domain：Java 服务间领域事件通信</li>
 *     <li>integration：Java 与 C/Python 跨语言集成通信</li>
 *     <li>internal：Java 内部模块异步通信</li>
 * </ul>
 *
 * @Author ByDWL
 */
@Configuration
public class RabbitMqConfig {

    /**
     * 消息受信包
     * <p>
     * 消费端按消息头 {@code __TypeId__} 还原类型时逐包校验，且是精确包名匹配，
     * 因此必须逐个列出领域事件所在包；新增业务域事件包时同步补充，
     * {@code JacksonMessageConverterTest} 会扫描全部领域事件类校验是否有遗漏
     */
    static final List<String> TRUSTED_PACKAGES = List.of(
            "com.dwl.model.domain.code_analysis.event",
            "com.dwl.model.domain.execution.event",
            "com.dwl.model.domain.system.event");

    /* ============================================================
     * 场景一：领域事件通信 (Domain Events, Java <-> Java)
     * ============================================================ */

    // ============================================================
    // 场景二：跨语言集成通信（Java <-> C/Python）
    // ============================================================

    // ============================================================
    // 场景三：内部模块异步通信（Java <-> Java）
    // ============================================================
    // ============================================================
    // 路由键常量（生产者与绑定共用）
    // ============================================================
    /* ============================================================
     * 单步调试控制通道
     * 复用 RabbitMQ, 不引入 WebSocket/SSE
     * ============================================================ */

    /**
     * 按延迟时长选择重试延迟队列名
     * <p>
     * 取不小于延迟的最小 TTL 分级；超过最大分级时使用最大分级，保证不会早于预期时间重试
     *
     * @param delayMs 延迟毫秒数
     * @return 队列名
     */
    public static String retryDelayQueueName(long delayMs) {
        long level = EXECUTION_RETRY_DELAY_LEVELS_MS[EXECUTION_RETRY_DELAY_LEVELS_MS.length - 1];
        for (long candidate : EXECUTION_RETRY_DELAY_LEVELS_MS) {
            if (Math.max(0L, delayMs) <= candidate) {
                level = candidate;
                break;
            }
        }
        return EXECUTION_TASK_RETRY_DELAY_QUEUE_PREFIX + (level / 1000);
    }

    /**
     * 构造节点专属调试执行队列名（由执行节点声明并绑定）
     *
     * @param nodeId 执行节点 ID
     * @return 队列名
     */
    public static String debugTaskExecuteQueue(Long nodeId) {
        return EXECUTION_TASK_EXECUTE_NODE_QUEUE_PREFIX + nodeId;
    }

    /**
     * 构造节点专属调试执行路由键
     *
     * @param nodeId 执行节点 ID
     * @return 路由键
     */
    public static String debugTaskExecuteRoutingKey(Long nodeId) {
        return EXECUTION_TASK_EXECUTE_NODE_ROUTING_KEY_PREFIX + nodeId;
    }

    /**
     * 构造节点专属调试控制队列名（由执行节点声明并绑定）
     *
     * @param nodeId 执行节点 ID
     * @return 队列名
     */
    public static String debugControlQueue(Long nodeId) {
        return DEBUG_CONTROL_QUEUE_PREFIX + nodeId;
    }

    /**
     * 构造节点专属调试控制路由键
     *
     * @param nodeId 执行节点 ID
     * @return 路由键
     */
    public static String debugControlRoutingKey(Long nodeId) {
        return DEBUG_CONTROL_ROUTING_KEY_PREFIX + nodeId;
    }

    /**
     * 领域事件交换机（主题模式）
     *
     * @return 交换机实例
     */
    @Bean
    public TopicExchange domainEventExchange() {
        return new TopicExchange(DOMAIN_EVENT_EXCHANGE, true, false);
    }

    /**
     * C 引擎集成交换机（主题模式）
     *
     * @return 交换机实例
     */
    @Bean
    public TopicExchange cEngineExchange() {
        return new TopicExchange(C_ENGINE_EXCHANGE, true, false);
    }

    /**
     * Python AI 集成交换机（主题模式）
     *
     * @return 交换机实例
     */
    @Bean
    public TopicExchange pythonAiExchange() {
        return new TopicExchange(PYTHON_AI_EXCHANGE, true, false);
    }

    /**
     * 执行节点集成交换机（主题模式）
     *
     * @return 交换机实例
     */
    @Bean
    public TopicExchange executionExchange() {
        return new TopicExchange(EXECUTION_EXCHANGE, true, false);
    }

    /**
     * 调试控制交换机（主题模式）
     *
     * @return 交换机实例
     */
    @Bean
    public TopicExchange debugControlExchange() {
        return new TopicExchange(DEBUG_CONTROL_EXCHANGE, true, false);
    }

    /**
     * 领域事件队列（持久化）
     * <p>
     * 反序列化失败、无处理器或全部处理器失败的消息进入领域事件死信队列归档
     *
     * @return 队列实例
     */
    @Bean
    public Queue domainEventQueue() {
        return QueueBuilder.durable(DOMAIN_EVENT_QUEUE)
                .deadLetterExchange(DOMAIN_EVENT_DLX_EXCHANGE)
                .deadLetterRoutingKey(DOMAIN_EVENT_DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    /**
     * 领域事件死信交换机（主题模式）
     *
     * @return 交换机实例
     */
    @Bean
    public TopicExchange domainEventDeadLetterExchange() {
        return new TopicExchange(DOMAIN_EVENT_DLX_EXCHANGE, true, false);
    }

    /**
     * 领域事件死信队列（持久化）
     *
     * @return 队列实例
     */
    @Bean
    public Queue domainEventDeadLetterQueue() {
        return QueueBuilder.durable(DOMAIN_EVENT_DEAD_LETTER_QUEUE).build();
    }

    /**
     * C 引擎任务执行指令队列（持久化）
     *
     * @return 队列实例
     */
    @Bean
    public Queue cEngineTaskExecuteQueue() {
        return QueueBuilder.durable(C_ENGINE_TASK_EXECUTE_QUEUE).build();
    }

    /**
     * C 引擎任务执行结果队列（持久化）
     *
     * @return 队列实例
     */
    @Bean
    public Queue cEngineTaskResultQueue() {
        return QueueBuilder.durable(C_ENGINE_TASK_RESULT_QUEUE).build();
    }

    /**
     * Python AI 风险评估指令队列（持久化）
     *
     * @return 队列实例
     */
    @Bean
    public Queue pythonAiRiskAssessQueue() {
        return QueueBuilder.durable(PYTHON_AI_RISK_ASSESS_QUEUE).build();
    }

    /**
     * Python AI 风险评估结果队列（持久化）
     *
     * @return 队列实例
     */
    @Bean
    public Queue pythonAiRiskResultQueue() {
        return QueueBuilder.durable(PYTHON_AI_RISK_RESULT_QUEUE).build();
    }

    /**
     * 执行域死信交换机（主题模式）
     *
     * @return 交换机实例
     */
    @Bean
    public TopicExchange executionDeadLetterExchange() {
        return new TopicExchange(EXECUTION_DLX_EXCHANGE, true, false);
    }

    /**
     * 执行域死信队列（持久化）
     *
     * @return 队列实例
     */
    @Bean
    public Queue executionDeadLetterQueue() {
        return QueueBuilder.durable(EXECUTION_DEAD_LETTER_QUEUE).build();
    }

    /**
     * 任务执行指令队列（持久化）
     * <p>
     * 10 分钟未被消费或积压超过 10000 条时，消息进入执行域死信队列
     *
     * @return 队列实例
     */
    @Bean
    public Queue executionTaskExecuteQueue() {
        return QueueBuilder.durable(EXECUTION_TASK_EXECUTE_QUEUE)
                .ttl(EXECUTION_COMMAND_TTL_MS)
                .maxLength(EXECUTION_QUEUE_MAX_LENGTH)
                .deadLetterExchange(EXECUTION_DLX_EXCHANGE)
                .deadLetterRoutingKey(EXECUTION_DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    /**
     * 任务重试延迟队列组（按 TTL 分级，持久化）
     * <p>
     * 每个队列固定一个 TTL 分级，到期后经死信路由回到执行指令队列；队列级 TTL 相同，
     * 不同延迟不再互相阻塞。按分级拆分后长 TTL 消息不会推迟短 TTL 消息
     *
     * @return 队列声明集合
     */
    @Bean
    public Declarables executionTaskRetryDelayQueues() {
        List<Queue> queues = Arrays.stream(EXECUTION_RETRY_DELAY_LEVELS_MS)
                .mapToObj(level -> QueueBuilder.durable(EXECUTION_TASK_RETRY_DELAY_QUEUE_PREFIX + (level / 1000))
                        .ttl((int) level)
                        .maxLength(EXECUTION_QUEUE_MAX_LENGTH)
                        .deadLetterExchange(EXECUTION_EXCHANGE)
                        .deadLetterRoutingKey(EXECUTION_COMMAND_TASK_EXECUTE_ROUTING_KEY)
                        .build())
                .toList();
        return new Declarables(new ArrayList<>(queues));
    }

    /**
     * 任务执行结果队列（持久化）
     * <p>
     * 5 分钟未被消费或积压超过 10000 条时，消息进入执行域死信队列
     *
     * @return 队列实例
     */
    @Bean
    public Queue executionTaskResultQueue() {
        return QueueBuilder.durable(EXECUTION_TASK_RESULT_QUEUE)
                .ttl(EXECUTION_RESULT_TTL_MS)
                .maxLength(EXECUTION_QUEUE_MAX_LENGTH)
                .deadLetterExchange(EXECUTION_DLX_EXCHANGE)
                .deadLetterRoutingKey(EXECUTION_DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    /**
     * 执行结果重试延迟队列组（按 TTL 分级，持久化）
     * <p>
     * 每个队列固定一个 TTL 分级，到期后经死信路由回到执行结果队列；与指令方向的分级队列
     * 相互独立，避免结果重试受指令队列 TTL 约束
     *
     * @param properties 执行结果重试配置
     * @return 队列声明集合
     */
    @Bean
    public Declarables executionResultRetryDelayQueues(ExecutionResultRetryProperties properties) {
        List<Queue> queues = Arrays.stream(properties.getRetryDelaysMs())
                .mapToObj(level -> QueueBuilder.durable(EXECUTION_RESULT_RETRY_DELAY_QUEUE_PREFIX + (level / 1000))
                        .ttl((int) level)
                        .maxLength(EXECUTION_QUEUE_MAX_LENGTH)
                        .deadLetterExchange(EXECUTION_EXCHANGE)
                        .deadLetterRoutingKey(EXECUTION_RESULT_TASK_EXECUTE_ROUTING_KEY)
                        .build())
                .toList();
        return new Declarables(new ArrayList<>(queues));
    }

    /**
     * 节点心跳队列（持久化）
     * <p>
     * 心跳只反映瞬时在线状态，60 秒过期且最多保留 1000 条，不绑死信
     *
     * @return 队列实例
     */
    @Bean
    public Queue executionNodeHeartbeatQueue() {
        return QueueBuilder.durable(EXECUTION_NODE_HEARTBEAT_QUEUE)
                .ttl(EXECUTION_HEARTBEAT_TTL_MS)
                .maxLength(EXECUTION_HEARTBEAT_MAX_LENGTH)
                .build();
    }

    /**
     * 执行过程日志队列（持久化）
     * <p>
     * 日志只用于实时观察，积压超过 20000 条时丢弃最旧消息，不绑死信
     *
     * @return 队列实例
     */
    @Bean
    public Queue executionLogQueue() {
        return QueueBuilder.durable(EXECUTION_LOG_QUEUE)
                .maxLength(EXECUTION_LOG_MAX_LENGTH)
                .build();
    }

    /**
     * 内部事件队列（持久化）
     *
     * @return 队列实例
     */
    @Bean
    public Queue internalEventQueue() {
        return QueueBuilder.durable(INTERNAL_EVENT_QUEUE).build();
    }

    /**
     * 领域事件绑定：队列绑定通配路由键，消费全部领域事件
     *
     * @return 绑定关系
     */
    @Bean
    public Binding domainEventBinding() {
        return BindingBuilder.bind(domainEventQueue()).to(domainEventExchange()).with(DOMAIN_EVENT_ROUTING_KEY);
    }

    /**
     * 领域事件死信队列绑定：通配路由键承接全部领域事件死信
     *
     * @return 绑定关系
     */
    @Bean
    public Binding domainEventDeadLetterBinding() {
        return BindingBuilder.bind(domainEventDeadLetterQueue()).to(domainEventDeadLetterExchange())
                .with(DOMAIN_EVENT_DEAD_LETTER_ROUTING_KEY);
    }

    /**
     * C 引擎指令绑定
     *
     * @return 绑定关系
     */
    @Bean
    public Binding cEngineTaskExecuteBinding() {
        return BindingBuilder.bind(cEngineTaskExecuteQueue()).to(cEngineExchange())
                .with(C_ENGINE_COMMAND_TASK_EXECUTE_ROUTING_KEY);
    }

    /**
     * C 引擎结果绑定
     *
     * @return 绑定关系
     */
    @Bean
    public Binding cEngineTaskResultBinding() {
        return BindingBuilder.bind(cEngineTaskResultQueue()).to(cEngineExchange())
                .with(C_ENGINE_RESULT_TASK_EXECUTE_ROUTING_KEY);
    }

    /**
     * Python AI 指令绑定
     *
     * @return 绑定关系
     */
    @Bean
    public Binding pythonAiRiskAssessBinding() {
        return BindingBuilder.bind(pythonAiRiskAssessQueue()).to(pythonAiExchange())
                .with(PYTHON_AI_COMMAND_RISK_ASSESS_ROUTING_KEY);
    }

    /**
     * Python AI 结果绑定
     *
     * @return 绑定关系
     */
    @Bean
    public Binding pythonAiRiskResultBinding() {
        return BindingBuilder.bind(pythonAiRiskResultQueue()).to(pythonAiExchange())
                .with(PYTHON_AI_RESULT_RISK_ASSESS_ROUTING_KEY);
    }

    /**
     * 任务执行指令绑定
     *
     * @return 绑定关系
     */
    @Bean
    public Binding executionTaskExecuteBinding() {
        return BindingBuilder.bind(executionTaskExecuteQueue()).to(executionExchange())
                .with(EXECUTION_COMMAND_TASK_EXECUTE_ROUTING_KEY);
    }

    /**
     * 任务执行结果绑定
     *
     * @return 绑定关系
     */
    @Bean
    public Binding executionTaskResultBinding() {
        return BindingBuilder.bind(executionTaskResultQueue()).to(executionExchange())
                .with(EXECUTION_RESULT_TASK_EXECUTE_ROUTING_KEY);
    }

    /**
     * 节点心跳绑定
     *
     * @return 绑定关系
     */
    @Bean
    public Binding executionNodeHeartbeatBinding() {
        return BindingBuilder.bind(executionNodeHeartbeatQueue()).to(executionExchange())
                .with(EXECUTION_NODE_HEARTBEAT_ROUTING_KEY);
    }

    /**
     * 执行过程日志绑定
     *
     * @return 绑定关系
     */
    @Bean
    public Binding executionLogBinding() {
        return BindingBuilder.bind(executionLogQueue()).to(executionExchange())
                .with(EXECUTION_LOG_ROUTING_KEY);
    }

    /**
     * 执行域死信队列绑定：通配路由键承接执行域全部死信
     *
     * @return 绑定关系
     */
    @Bean
    public Binding executionDeadLetterBinding() {
        return BindingBuilder.bind(executionDeadLetterQueue()).to(executionDeadLetterExchange())
                .with(EXECUTION_DEAD_LETTER_ROUTING_KEY);
    }

    /**
     * 内部事件绑定（内部事件与领域事件共用交换机，以路由键前缀区分）
     *
     * @return 绑定关系
     */
    @Bean
    public Binding internalEventBinding() {
        return BindingBuilder.bind(internalEventQueue()).to(domainEventExchange()).with(INTERNAL_EVENT_ROUTING_KEY);
    }

    /**
     * JSON 消息转换器
     * <p>
     * 统一消息序列化：领域事件/内部事件按事件类序列化，跨语言契约按契约类序列化，
     * 字段命名需与 C/Python 端约定一致
     * <p>
     * 反序列化按消息头 {@code __TypeId__} 还原类型，必须显式声明受信包：
     * 默认受信包只有 {@code java.util}/{@code java.lang}，事件类所在的业务包不在其中，
     * 未声明时消费端会在类型还原阶段抛「is not in the trusted packages」，
     * 消息被反复重投而无法消费
     *
     * @return 消息转换器实例
     */
    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new JacksonJsonMessageConverter(TRUSTED_PACKAGES.toArray(String[]::new));
    }

    /**
     * 监听容器工厂
     * <p>
     * 使用 JSON 转换器并启用手动确认，保证跨语言消息可靠投递
     *
     * @param connectionFactory 连接工厂
     * @return 监听容器工厂
     */
    @Bean
    public SimpleRabbitListenerContainerFactory mq_ListenerContainerFactory(ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jacksonMessageConverter());
        factory.setAcknowledgeMode(AcknowledgeMode.MANUAL);
        factory.setPrefetchCount(10);
        return factory;
    }

}
