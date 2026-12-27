-- Flyway V3：测试管理域建表

-- 3.1 页面元素对象库
CREATE TABLE IF NOT EXISTS `page_element`
(
    `id`                   bigint       NOT NULL COMMENT '元素ID',
    `element_code`         varchar(128) NOT NULL COMMENT '元素编码（别名）',
    `element_name`         varchar(128) NOT NULL COMMENT '元素名称',
    `page_name`            varchar(128)          DEFAULT NULL COMMENT '所属页面',
    `locator_type`         varchar(32)  NOT NULL COMMENT '主定位类型：css/xpath/id/data-testid/name',
    `locator_value`        varchar(512) NOT NULL COMMENT '主定位值',
    `backup_locator_type`  varchar(32)           DEFAULT NULL COMMENT '备份定位类型',
    `backup_locator_value` varchar(512)          DEFAULT NULL COMMENT '备份定位值',
    `description`          varchar(256)          DEFAULT NULL COMMENT '描述',
    `source`               varchar(16)  NOT NULL DEFAULT 'manual' COMMENT '来源：auto/manual/hybrid',
    `status`               tinyint      NOT NULL DEFAULT '1' COMMENT '状态：1-启用、0-禁用',
    `is_delete`            tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`           datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`           datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `page_key`             char(64) GENERATED ALWAYS AS ((case
                                                              when (`is_delete` = 0) then sha2(
                                                                      concat(ifnull(`page_name`, _utf8mb4''),
                                                                             _utf8mb4'|', `locator_type`, _utf8mb4'|',
                                                                             `locator_value`), 256)
        end)) STORED COMMENT '活动行定位键：页面+定位类型+定位值的SHA-256，逻辑删除后为NULL',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_element_code` (`element_code`),
    UNIQUE KEY `uk_page_key` (`page_key`),
    KEY `idx_page_name` (`page_name`),
    KEY `idx_source` (`source`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='页面元素对象库';

-- 3.2 测试用例
CREATE TABLE IF NOT EXISTS `test_case`
(
    `id`                bigint       NOT NULL COMMENT '用例ID',
    `case_no`           varchar(32)  NOT NULL COMMENT '用例编号：TC-NNNN',
    `case_name`         varchar(256) NOT NULL COMMENT '用例名称',
    `module_name`       varchar(64)           DEFAULT NULL COMMENT '所属模块',
    `source`            varchar(16)  NOT NULL DEFAULT 'manual' COMMENT '来源：auto/manual/hybrid',
    `automation_status` varchar(16)           DEFAULT NULL COMMENT '自动化状态：automated/partial/manual/unknown，由 source 派生',
    `generation_source` varchar(16)           DEFAULT NULL COMMENT 'AI生成来源：llm/heuristic，NULL 表示非AI生成',
    `status`            varchar(16)  NOT NULL DEFAULT 'active' COMMENT '状态：active-正常、unstable-不稳定、disabled-失效、draft-草稿',
    `health_score`      int          NOT NULL DEFAULT '100' COMMENT '健康度评分(0-100)',
    `priority`          varchar(8)   NOT NULL DEFAULT 'P2' COMMENT '优先级：P0/P1/P2',
    `version`           int          NOT NULL DEFAULT '1' COMMENT '版本号（乐观锁）',
    `description`       text COMMENT '用例描述',
    `pre_condition`     text COMMENT '前置条件',
    `env_id`            bigint                DEFAULT NULL COMMENT '执行环境ID',
    `project_id`        bigint                DEFAULT NULL COMMENT '项目ID，NULL 表示未归属项目',
    `version_id`        bigint                DEFAULT NULL COMMENT '需求版本ID，NULL 表示未归属版本',
    `created_by`        bigint                DEFAULT NULL COMMENT '创建人ID',
    `last_modified_by`  bigint                DEFAULT NULL COMMENT '最后修改人ID',
    `is_delete`         tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`        datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`        datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `active_case_key`   varchar(384) GENERATED ALWAYS AS ((case
                                                               when (`is_delete` = 0) then concat(
                                                                       ifnull(`project_id`, 0), _utf8mb4':',
                                                                       ifnull(`version_id`, 0), _utf8mb4':',
                                                                       ifnull(`module_name`, _utf8mb4''), _utf8mb4':',
                                                                       `case_name`)
        end)) STORED COMMENT '活动行唯一键：项目+版本+模块+用例名，逻辑删除后为NULL',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_case_no` (`case_no`),
    UNIQUE KEY `uk_active_case` (`active_case_key`),
    KEY `idx_module` (`module_name`),
    KEY `idx_source` (`source`),
    KEY `idx_status` (`status`),
    KEY `idx_health` (`health_score`),
    KEY `idx_is_delete` (`is_delete`),
    KEY `idx_automation_status` (`automation_status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='测试用例';

-- 3.3 用例步骤
CREATE TABLE IF NOT EXISTS `case_step`
(
    `id`           bigint      NOT NULL COMMENT '步骤ID',
    `case_id`      bigint      NOT NULL COMMENT '用例ID',
    `step_order`   int         NOT NULL COMMENT '步骤顺序（从1开始）',
    `element_id`   bigint               DEFAULT NULL COMMENT '操作元素ID',
    `action_type`  varchar(32) NOT NULL COMMENT '动作类型：click/fill/select/waitFor/hover/scroll/navigate/assert',
    `action_value` varchar(512)         DEFAULT NULL COMMENT '输入值（动作参数）',
    `assert_type`  varchar(32)          DEFAULT NULL COMMENT '断言类型：url_contains/visible/text_match/value_contains/attribute',
    `assert_value` varchar(512)         DEFAULT NULL COMMENT '断言期望值',
    `wait_timeout` int                  DEFAULT NULL COMMENT '等待超时（毫秒）',
    `description`  varchar(256)         DEFAULT NULL COMMENT '步骤描述',
    `is_delete`    tinyint     NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`   datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`   datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_case_id_order` (`case_id`, `step_order`),
    KEY `idx_element_id` (`element_id`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='用例步骤';

-- 3.4 用例版本历史
CREATE TABLE IF NOT EXISTS `case_version`
(
    `id`             bigint   NOT NULL COMMENT '版本ID',
    `case_id`        bigint   NOT NULL COMMENT '用例ID',
    `version`        int      NOT NULL COMMENT '版本号',
    `snapshot_json`  json     NOT NULL COMMENT '用例快照（含步骤完整数据）',
    `change_summary` varchar(256)      DEFAULT NULL COMMENT '变更摘要',
    `modified_by`    bigint            DEFAULT NULL COMMENT '修改人ID',
    `is_delete`      tinyint  NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`     datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`     datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_case_version` (`case_id`, `version`),
    KEY `idx_case_id` (`case_id`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='用例版本历史';

-- 3.5 用例标签
CREATE TABLE IF NOT EXISTS `case_tag`
(
    `id`         bigint      NOT NULL COMMENT '标签ID',
    `tag_name`   varchar(64) NOT NULL COMMENT '标签名称',
    `tag_color`  varchar(16)          DEFAULT NULL COMMENT '标签颜色',
    `is_delete`  tinyint     NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at` datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tag_name` (`tag_name`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='用例标签';

-- 3.6 用例标签关联
CREATE TABLE IF NOT EXISTS `case_tag_relation`
(
    `id`         bigint   NOT NULL COMMENT '用例标签关联ID',
    `case_id`    bigint   NOT NULL COMMENT '用例ID',
    `tag_id`     bigint   NOT NULL COMMENT '标签ID',
    `is_delete`  tinyint  NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_case_tag` (`case_id`, `tag_id`),
    KEY `idx_tag_id` (`tag_id`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='用例标签关联';

-- 3.7 业务链路
CREATE TABLE IF NOT EXISTS `business_link`
(
    `id`               bigint       NOT NULL COMMENT '链路ID',
    `link_no`          varchar(32)  NOT NULL COMMENT '链路编号：BL-NNNN',
    `link_name`        varchar(256) NOT NULL COMMENT '链路名称',
    `description`      text COMMENT '链路描述',
    `source`           varchar(16)  NOT NULL DEFAULT 'manual' COMMENT '来源：auto/manual/hybrid',
    `status`           tinyint      NOT NULL DEFAULT '1' COMMENT '状态：1-启用、0-禁用',
    `version`          int          NOT NULL DEFAULT '1' COMMENT '版本号（乐观锁）',
    `created_by`       bigint                DEFAULT NULL COMMENT '创建人ID',
    `last_modified_by` bigint                DEFAULT NULL COMMENT '最后修改人ID',
    `is_delete`        tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_link_no` (`link_no`),
    KEY `idx_source` (`source`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='业务链路';

-- 3.8 链路节点
CREATE TABLE IF NOT EXISTS `link_node`
(
    `id`              bigint       NOT NULL COMMENT '节点ID',
    `link_id`         bigint       NOT NULL COMMENT '所属链路ID',
    `node_order`      int          NOT NULL COMMENT '节点顺序',
    `node_type`       varchar(32)  NOT NULL COMMENT '节点类型：frontend_page/backend_api/backend_service/database_table',
    `node_name`       varchar(256) NOT NULL COMMENT '节点名称',
    `node_identifier` varchar(512)          DEFAULT NULL COMMENT '节点标识（如接口路径、表名）',
    `assert_rule`     varchar(512)          DEFAULT NULL COMMENT '断言规则',
    `is_delete`       tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`      datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`      datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_link_id_order` (`link_id`, `node_order`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='链路节点';

-- 3.9 用例与链路关联
CREATE TABLE IF NOT EXISTS `case_link_relation`
(
    `id`         bigint   NOT NULL COMMENT '用例与链路关联ID',
    `case_id`    bigint   NOT NULL COMMENT '用例ID',
    `link_id`    bigint   NOT NULL COMMENT '链路ID',
    `is_delete`  tinyint  NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_case_link` (`case_id`, `link_id`),
    KEY `idx_link_id` (`link_id`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='用例与链路关联';

-- 3.10 用例与变更分析关联
CREATE TABLE IF NOT EXISTS `case_analysis_relation`
(
    `id`              bigint      NOT NULL COMMENT '用例与变更分析关联ID',
    `case_id`         bigint      NOT NULL COMMENT '用例ID',
    `analysis_id`     bigint      NOT NULL COMMENT '分析ID',
    `affected_type`   varchar(32) NOT NULL DEFAULT 'modified' COMMENT '影响类型：added-新增影响、modified-修改影响、deleted-删除影响、risk_affected-风险影响',
    `handling_status` varchar(16)          DEFAULT NULL COMMENT '处理状态：pending-待处理、tested-已测试、bypassed-已绕过',
    `is_delete`       tinyint     NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`      datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`      datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_case_analysis` (`case_id`, `analysis_id`),
    KEY `idx_analysis_id` (`analysis_id`),
    KEY `idx_handling_status` (`handling_status`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='用例与变更分析关联';

-- 3.11 测试数据集
CREATE TABLE IF NOT EXISTS `test_data_set`
(
    `id`          bigint       NOT NULL COMMENT '数据集ID',
    `set_name`    varchar(128) NOT NULL COMMENT '数据集名称',
    `description` varchar(256)          DEFAULT NULL COMMENT '描述',
    `data_json`   json         NOT NULL COMMENT '数据内容（键值对JSON）',
    `source`      varchar(16)  NOT NULL DEFAULT 'manual' COMMENT '来源：auto/manual',
    `created_by`  bigint                DEFAULT NULL COMMENT '创建人ID',
    `is_delete`   tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`  datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`  datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_source` (`source`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='测试数据集';

-- 3.12 环境变量
CREATE TABLE IF NOT EXISTS `env_variable`
(
    `id`          bigint        NOT NULL COMMENT '变量ID',
    `env_id`      bigint                 DEFAULT NULL COMMENT '环境ID（NULL表示全局）',
    `var_key`     varchar(128)  NOT NULL COMMENT '变量键',
    `var_value`   varchar(1024) NOT NULL COMMENT '变量值（敏感变量存 v1: 前缀 AES-GCM 密文）',
    `description` varchar(256)           DEFAULT NULL COMMENT '描述',
    `is_secret`   tinyint       NOT NULL DEFAULT '0' COMMENT '是否敏感变量：0-否、1-是',
    `is_delete`   tinyint       NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`  datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`  datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_env_key` ((coalesce(`env_id`, 0)), `var_key`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='环境变量';

-- 3.13 用例与测试数据集关联
CREATE TABLE IF NOT EXISTS `case_data_set_relation`
(
    `id`          bigint   NOT NULL COMMENT '关联ID',
    `case_id`     bigint   NOT NULL COMMENT '用例ID',
    `data_set_id` bigint   NOT NULL COMMENT '数据集ID',
    `is_delete`   tinyint  NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`  datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`  datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_case_dataset` (`case_id`, `data_set_id`),
    KEY `idx_data_set_id` (`data_set_id`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='用例与测试数据集关联';

-- 3.14 用例与影响范围匹配规则
CREATE TABLE IF NOT EXISTS `case_scope_relation`
(
    `id`                 bigint       NOT NULL COMMENT '匹配规则ID',
    `case_id`            bigint       NOT NULL COMMENT '用例ID',
    `scope_type`         varchar(32)  NOT NULL COMMENT '范围类型：frontend_page/frontend_component/backend_api/backend_service/database_table',
    `scope_path_pattern` varchar(512) NOT NULL COMMENT '范围路径模式：精确值或以*结尾的前缀',
    `is_delete`          tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`         datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`         datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_case_scope` (`case_id`, `scope_type`, `scope_path_pattern`),
    KEY `idx_scope_type` (`scope_type`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='用例与影响范围匹配规则';
