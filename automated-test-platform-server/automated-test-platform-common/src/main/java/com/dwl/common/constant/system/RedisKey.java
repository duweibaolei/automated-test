package com.dwl.common.constant.system;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 系统业务 Redis 键常量
 *
 * @Author ByDWL
 */
public final class RedisKey {

    /**
     * 登录令牌键前缀，完整键为前缀加用户 ID
     */
    public static final String LOGIN_TOKEN = "auth:login:token:";
    /**
     * 执行节点运行态键前缀，完整键为前缀加节点名
     */
    public static final String EXEC_NODE_RUNTIME = "atp:node:runtime:";
    /**
     * 执行日志缓存键前缀，完整键为前缀加执行记录 ID
     */
    public static final String EXECUTION_LOG = "atp:exec:log:";
    /**
     * 执行活跃标记键前缀，完整键为前缀加执行记录 ID
     */
    public static final String EXECUTION_ACTIVITY = "atp:exec:activity:";

    /* ============================================================
     *  字典管理
     * ============================================================ */

    /**
     * 完整的键格式：dict:type:{type code}
     */
    public static final String DICT_TYPE_KEY = "dict:type:";

    /**
     * 完整的键格式：dict:data:{type code}
     */
    public static final String DICT_DATA_KEY = "dict:data:";

    /* ============================================================
     *  任务状态
     * ============================================================ */

    /**
     * 完整的键格式：task:status:{taskId}
     */
    public static final String TASK_STATUS_KEY = "task:status:";

    /* ============================================================
     *  领域事件消费去重
     * ============================================================ */

    /**
     * 领域事件消费去重键前缀
     * 完整的键格式：domain:event:dedup:{eventId}
     */
    public static final String DOMAIN_EVENT_DEDUP_KEY = "domain:event:dedup:";

    /**
     * 领域事件发布失败待补发队列哈希键，字段为 eventId，值为待补发事件 JSON
     */
    public static final String DOMAIN_EVENT_RETRY_KEY = "atp:domain:event:retry";

    private RedisKey() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}