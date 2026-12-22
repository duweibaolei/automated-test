-- Flyway V24：执行结果受理失败记录（TD-192）
-- 结果消息进入死信时记录一条元数据，供排查与后续重放使用；
-- 只保存失败摘要与异常类名，不保存原始报文，避免大报文进入业务库

CREATE TABLE IF NOT EXISTS execution_result_failure
(
    id
                  BIGINT
                              NOT
                                  NULL
        COMMENT
            '主键ID',
    execution_id
                  BIGINT
                                DEFAULT
                                    NULL
        COMMENT
            '执行记录ID，报文无法解析或缺失时为空',
    event_id
                  VARCHAR(64) NOT NULL COMMENT '消息事件ID，取消息ID，缺失时由消费端生成',
    error_class   VARCHAR(255)  DEFAULT NULL COMMENT '失败异常的类名',
    error_summary VARCHAR(1000) DEFAULT NULL COMMENT '失败摘要，超长截断',
    attempt INT NOT NULL DEFAULT 1 COMMENT '本消息已投递次数，首投为1',
    is_delete TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY
        (
         id
            ),
    KEY idx_is_delete
        (
         is_delete
            ),
    KEY idx_execution_id
        (
         execution_id
            ),
    KEY idx_event_id
        (
         event_id
            )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='执行结果受理失败记录';
