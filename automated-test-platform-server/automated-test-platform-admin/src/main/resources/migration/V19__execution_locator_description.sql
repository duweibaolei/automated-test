-- 执行步骤定位描述扩容（TD-187）
--
-- 节点回传完整定位描述 primary/backup:类型:值；page_element 的定位值最长 512 字符，
-- 原 VARCHAR(32) 在长定位符（如 primary:css:button[type="submit"]）写入时报
-- Data too long，导致整个结果受理事务回滚。
-- 与 Database/04 的 execution_step_result 及 08_upgrade_existing_db.sql 的 8.48 保持一致。
-- 不修改已执行的 V4，避免 Flyway checksum 校验失败。
-- 回滚：先清理超过 32 字符的定位描述，再 MODIFY locator_used VARCHAR(32)。

ALTER TABLE execution_step_result MODIFY COLUMN locator_used VARCHAR (
    600
) DEFAULT NULL COMMENT '使用的定位描述: primary/backup:定位类型:定位值';
