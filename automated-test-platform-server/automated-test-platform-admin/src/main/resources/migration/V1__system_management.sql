-- Flyway V1：系统管理域建表


-- 1.1 系统用户
CREATE TABLE IF NOT EXISTS `sys_user`
(
    `id`              bigint       NOT NULL COMMENT '用户ID',
    `username`        varchar(64)  NOT NULL COMMENT '用户名',
    `password`        varchar(128) NOT NULL COMMENT '密码（加密）',
    `real_name`       varchar(64)           DEFAULT NULL COMMENT '真实姓名',
    `email`           varchar(128)          DEFAULT NULL COMMENT '邮箱',
    `avatar`          varchar(256)          DEFAULT NULL COMMENT '头像URL',
    `status`          tinyint      NOT NULL DEFAULT '1' COMMENT '状态：1-启用、0-禁用',
    `last_login_time` datetime              DEFAULT NULL COMMENT '最后登录时间',
    `is_delete`       tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`      datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`      datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `active_username` varchar(64) GENERATED ALWAYS AS ((case when (`is_delete` = 0) then `username` end)) STORED COMMENT '活动行唯一键：用户名，逻辑删除后为NULL',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_active_username` (`active_username`),
    KEY `idx_email` (`email`),
    KEY `idx_is_delete` (`is_delete`),
    KEY `idx_username` (`username`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='系统用户';

-- 1.2 系统角色
CREATE TABLE IF NOT EXISTS `sys_role`
(
    `id`               bigint      NOT NULL COMMENT '角色ID',
    `role_code`        varchar(64) NOT NULL COMMENT '角色编码',
    `role_name`        varchar(64) NOT NULL COMMENT '角色名称',
    `description`      varchar(256)         DEFAULT NULL COMMENT '描述',
    `status`           tinyint     NOT NULL DEFAULT '1' COMMENT '状态：1-启用、0-禁用',
    `is_delete`        tinyint     NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`       datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`       datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `active_role_code` varchar(64) GENERATED ALWAYS AS ((case when (`is_delete` = 0) then `role_code` end)) STORED COMMENT '活动行唯一键：角色编码，逻辑删除后为NULL',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_active_role_code` (`active_role_code`),
    KEY `idx_is_delete` (`is_delete`),
    KEY `idx_role_code` (`role_code`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='系统角色';

-- 1.3 系统权限
CREATE TABLE IF NOT EXISTS `sys_permission`
(
    `id`                     bigint       NOT NULL COMMENT '权限ID',
    `permission_code`        varchar(128) NOT NULL COMMENT '权限编码',
    `permission_name`        varchar(64)  NOT NULL COMMENT '权限名称',
    `resource_type`          varchar(32)  NOT NULL COMMENT '资源类型：menu-菜单、button-按钮、api-接口',
    `parent_id`              bigint                DEFAULT NULL COMMENT '父权限ID',
    `sort_order`             int          NOT NULL DEFAULT '0' COMMENT '排序',
    `status`                 tinyint      NOT NULL DEFAULT '1' COMMENT '状态：1-启用、0-禁用',
    `is_delete`              tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`             datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`             datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `active_permission_code` varchar(128) GENERATED ALWAYS AS ((case when (`is_delete` = 0) then `permission_code` end)) STORED COMMENT '活动行唯一键：权限编码，逻辑删除后为NULL',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_active_permission_code` (`active_permission_code`),
    KEY `idx_parent_id` (`parent_id`),
    KEY `idx_is_delete` (`is_delete`),
    KEY `idx_permission_code` (`permission_code`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='系统权限';

-- 1.4 用户角色关联
CREATE TABLE IF NOT EXISTS `sys_user_role`
(
    `id`         bigint   NOT NULL COMMENT '用户角色关联ID',
    `user_id`    bigint   NOT NULL COMMENT '用户ID',
    `role_id`    bigint   NOT NULL COMMENT '角色ID',
    `is_delete`  tinyint  NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_role` (`user_id`, `role_id`),
    KEY `idx_role_id` (`role_id`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='用户角色关联';

-- 1.5 角色权限关联
CREATE TABLE IF NOT EXISTS `sys_role_permission`
(
    `id`            bigint   NOT NULL COMMENT '角色权限关联ID',
    `role_id`       bigint   NOT NULL COMMENT '角色ID',
    `permission_id` bigint   NOT NULL COMMENT '权限ID',
    `is_delete`     tinyint  NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`    datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_permission` (`role_id`, `permission_id`),
    KEY `idx_permission_id` (`permission_id`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='角色权限关联';

-- 1.6 环境配置
CREATE TABLE IF NOT EXISTS `sys_environment`
(
    `id`              bigint       NOT NULL COMMENT '环境ID',
    `env_code`        varchar(64)  NOT NULL COMMENT '环境编码：test/staging/production',
    `env_name`        varchar(64)  NOT NULL COMMENT '环境名称',
    `base_url`        varchar(256) NOT NULL COMMENT '基础URL',
    `description`     varchar(256)          DEFAULT NULL COMMENT '描述',
    `status`          tinyint      NOT NULL DEFAULT '1' COMMENT '状态：1-启用、0-禁用',
    `is_delete`       tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`      datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`      datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `active_env_code` varchar(64) GENERATED ALWAYS AS ((case when (`is_delete` = 0) then `env_code` end)) STORED COMMENT '活动行唯一键：环境编码，逻辑删除后为NULL',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_active_env_code` (`active_env_code`),
    KEY `idx_is_delete` (`is_delete`),
    KEY `idx_env_code` (`env_code`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='环境配置';

-- 1.7 Git仓库配置
CREATE TABLE IF NOT EXISTS `sys_repository`
(
    `id`              bigint        NOT NULL COMMENT '仓库ID',
    `repo_name`       varchar(128)  NOT NULL COMMENT '仓库名称',
    `repo_url`        varchar(512)  NOT NULL COMMENT '仓库地址',
    `branch_default`  varchar(128)  NOT NULL DEFAULT 'main' COMMENT '默认分支',
    `credential_type` varchar(32)   NOT NULL DEFAULT 'ssh_key' COMMENT '认证方式: access_token/username_password/ssh_key/signature_key/certificate/oauth2_client',
    `credential_key`  varchar(1024) NOT NULL COMMENT '认证密钥(加密存储)',
    `webhook_url`     varchar(512)           DEFAULT NULL COMMENT 'Webhook回调地址',
    `webhook_secret`  varchar(128)           DEFAULT NULL COMMENT 'Webhook签名密钥',
    `status`          tinyint       NOT NULL DEFAULT '1' COMMENT '状态：1-启用、0-禁用',
    `is_delete`       tinyint       NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`      datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`      datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_repo_url` (`repo_url`(255)),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='Git仓库配置';

-- 1.8 字典类型
CREATE TABLE IF NOT EXISTS `sys_dict_type`
(
    `id`               bigint       NOT NULL COMMENT '字典类型ID',
    `dict_type`        varchar(64)  NOT NULL COMMENT '字典类型编码（唯一标识）',
    `dict_name`        varchar(128) NOT NULL COMMENT '字典类型名称',
    `description`      varchar(256)          DEFAULT NULL COMMENT '描述',
    `status`           tinyint      NOT NULL DEFAULT '1' COMMENT '状态：1-启用、0-禁用',
    `created_by`       bigint                DEFAULT NULL COMMENT '创建人ID',
    `is_delete`        tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `active_dict_type` varchar(64) GENERATED ALWAYS AS ((case when (`is_delete` = 0) then `dict_type` end)) STORED COMMENT '活动行唯一键：字典类型编码，逻辑删除后为NULL',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_active_dict_type` (`active_dict_type`),
    KEY `idx_is_delete` (`is_delete`),
    KEY `idx_dict_type` (`dict_type`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='字典类型';

-- 1.9 字典数据
CREATE TABLE IF NOT EXISTS `sys_dict_data`
(
    `id`                bigint       NOT NULL COMMENT '字典数据ID',
    `dict_type`         varchar(64)  NOT NULL COMMENT '所属字典类型编码',
    `dict_label`        varchar(128) NOT NULL COMMENT '字典标签（显示值）',
    `dict_value`        varchar(512) NOT NULL COMMENT '字典值（实际值，JSON 配置按原文保存）',
    `sort_order`        int          NOT NULL DEFAULT '0' COMMENT '排序（升序）',
    `css_class`         varchar(64)           DEFAULT NULL COMMENT '样式属性（如标签颜色）',
    `description`       varchar(256)          DEFAULT NULL COMMENT '描述',
    `status`            tinyint      NOT NULL DEFAULT '1' COMMENT '状态：1-启用、0-禁用',
    `created_by`        bigint                DEFAULT NULL COMMENT '创建人ID',
    `is_delete`         tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`        datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`        datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `active_type_value` varchar(577) GENERATED ALWAYS AS ((case
                                                               when (`is_delete` = 0)
                                                                   then concat(`dict_type`, _utf8mb4':', `dict_value`)
        end)) STORED COMMENT '活动行唯一键：字典类型+字典值，逻辑删除后为NULL',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_active_type_value` (`active_type_value`),
    KEY `idx_dict_type` (`dict_type`),
    KEY `idx_is_delete` (`is_delete`),
    KEY `idx_dict_type_value` (`dict_type`, `dict_value`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='字典数据';

-- 1.10 操作审计日志
CREATE TABLE IF NOT EXISTS `sys_audit_log`
(
    `id`             bigint      NOT NULL AUTO_INCREMENT COMMENT '审计ID',
    `operator_id`    bigint               DEFAULT NULL COMMENT '操作人ID',
    `operator_name`  varchar(64)          DEFAULT NULL COMMENT '操作人账号',
    `module`         varchar(64) NOT NULL COMMENT '业务模块',
    `action`         varchar(64) NOT NULL COMMENT '操作动作',
    `target_type`    varchar(64)          DEFAULT NULL COMMENT '操作对象类型',
    `target_id`      varchar(64)          DEFAULT NULL COMMENT '操作对象ID',
    `request_method` varchar(16)          DEFAULT NULL COMMENT 'HTTP方法',
    `request_path`   varchar(255)         DEFAULT NULL COMMENT '请求路径',
    `source_ip`      varchar(64)          DEFAULT NULL COMMENT '来源IP',
    `result`         varchar(16) NOT NULL COMMENT '结果：SUCCESS/FAILURE',
    `status`         tinyint     NOT NULL DEFAULT '1' COMMENT '状态：1-启用、0-禁用',
    `error_message`  varchar(512)         DEFAULT NULL COMMENT '失败原因',
    `duration_ms`    int                  DEFAULT NULL COMMENT '耗时（毫秒）',
    `created_at`     datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    `updated_at`     datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_operator_id` (`operator_id`),
    KEY `idx_module_action` (`module`, `action`),
    KEY `idx_created_at` (`created_at`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='操作审计日志';

-- 1.11 Git仓库分支缓存
CREATE TABLE IF NOT EXISTS `sys_repository_branch`
(
    `id`            bigint       NOT NULL COMMENT '分支记录ID',
    `repository_id` bigint       NOT NULL COMMENT '仓库ID',
    `branch_name`   varchar(255) NOT NULL COMMENT '分支名称',
    `is_default`    tinyint      NOT NULL DEFAULT '0' COMMENT '是否默认分支：1-是、0-否',
    `synced_at`     datetime              DEFAULT NULL COMMENT '本次同步时间',
    `is_delete`     tinyint      NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除、1-已删除',
    `created_at`    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_repo_branch` (`repository_id`, `branch_name`),
    KEY `idx_repo_default` (`repository_id`, `is_default`),
    KEY `idx_is_delete` (`is_delete`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='Git仓库分支缓存';
