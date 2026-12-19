/**
 * 消息通信常量
 * 维护与 Java 服务端一致的交换机、队列、路由键和消息属性
 *
 * @Author ByDWL
 */

export const EXCHANGE_TYPE = 'topic'

export const DEFAULT_RABBITMQ_HOST = 'localhost'
export const DEFAULT_RABBITMQ_PORT = 5672
export const DEFAULT_RABBITMQ_USER = 'guest'
export const DEFAULT_RABBITMQ_PASSWORD = 'guest'
export const DEFAULT_RABBITMQ_VHOST = '/'
export const ROOT_VHOST_PATH = '%2F'

export const DEFAULT_EXECUTION_EXCHANGE = 'atp.integration.execution.exchange'
export const DEFAULT_EXECUTION_COMMAND_QUEUE =
    'atp.integration.execution.task.execute'
export const DEFAULT_EXECUTION_COMMAND_ROUTING_KEY =
    'execution.command.task-execute'
export const DEFAULT_EXECUTION_RESULT_ROUTING_KEY =
    'execution.result.task-execute'
export const DEFAULT_EXECUTION_LOG_ROUTING_KEY = 'execution.log'

export const DEFAULT_DEBUG_EXCHANGE = 'atp.execution.debug'
export const DEBUG_EXECUTION_QUEUE_PREFIX = 'atp.execution.task.execute.node.'
export const DEBUG_EXECUTION_ROUTING_KEY_PREFIX = 'execution.task.execute.node.'
export const DEBUG_CONTROL_QUEUE_PREFIX = 'atp.debug.control.'
export const DEBUG_CONTROL_ROUTING_KEY_PREFIX = 'debug.control.'

// 任务取消指令按节点隔离，避免多节点共享队列时确认不属于自己的取消消息
export const CANCEL_QUEUE_PREFIX = 'atp.integration.execution.task.cancel.'
export const CANCEL_ROUTING_KEY_PREFIX = 'execution.command.task-cancel.'

export const DEAD_LETTER_EXCHANGE = 'atp.integration.execution.dlx'
export const DEAD_LETTER_ROUTING_KEY = '#'
export const COMMAND_QUEUE_TTL_MS = 600000
export const COMMAND_QUEUE_MAX_LENGTH = 10000

// 指令队列参数必须与 Java RabbitMqConfig 逐项一致，不能由环境变量覆盖
export const COMMAND_QUEUE_ARGUMENTS = Object.freeze({
    'x-message-ttl': COMMAND_QUEUE_TTL_MS,
    'x-max-length': COMMAND_QUEUE_MAX_LENGTH,
    'x-dead-letter-exchange': DEAD_LETTER_EXCHANGE,
    'x-dead-letter-routing-key': DEAD_LETTER_ROUTING_KEY,
})

// 调试队列与取消队列只需死信参数，与共享指令队列的死信口径保持一致
export const DEAD_LETTER_QUEUE_ARGUMENTS = Object.freeze({
    'x-dead-letter-exchange': DEAD_LETTER_EXCHANGE,
    'x-dead-letter-routing-key': DEAD_LETTER_ROUTING_KEY,
})

export const MESSAGE_CONTENT_TYPE = 'application/json'
export const MESSAGE_CONTENT_ENCODING = 'utf-8'
export const RESULT_MESSAGE_TYPE = 'execution-result'
export const LOG_MESSAGE_TYPE = 'execution-log'
