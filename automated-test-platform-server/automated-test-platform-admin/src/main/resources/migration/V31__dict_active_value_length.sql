-- Flyway V31：扩容字典活动行唯一键生成列
--
-- V30 将 sys_dict_data.dict_value 扩容为 VARCHAR(512) 以保存登录 JSON 配置；
-- V26 建立的 active_type_value 仍为 VARCHAR(193)，长 JSON 会被截断后再进入唯一键，
-- 无法完整表达 dict_type + dict_value 的唯一性。这里同步扩容为 VARCHAR(577)
-- （dict_type 64 + 分隔符 1 + dict_value 512），utf8mb4 下唯一索引长度约 2308 字节，
-- 仍低于 InnoDB DYNAMIC 行格式 3072 字节索引上限。

ALTER TABLE sys_dict_data
    DROP INDEX uk_active_type_value;

ALTER TABLE sys_dict_data
    MODIFY COLUMN active_type_value VARCHAR(577)
        GENERATED ALWAYS AS (CASE WHEN is_delete = 0 THEN CONCAT(dict_type, ':', dict_value) ELSE NULL END) STORED
        COMMENT '活动行唯一键：字典类型+字典值，逻辑删除后为NULL';

ALTER TABLE sys_dict_data
    ADD UNIQUE KEY uk_active_type_value (active_type_value);
