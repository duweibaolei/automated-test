-- Git 仓库分支缓存（TD-173）

CREATE TABLE IF NOT EXISTS sys_repository_branch
(
    id
        BIGINT
                     NOT
                         NULL
        COMMENT
            '分支记录ID',
    repository_id
        BIGINT
                     NOT
                         NULL
        COMMENT
            '仓库ID',
    branch_name
        VARCHAR(255) NOT NULL COMMENT '分支名称',
    is_default TINYINT NOT NULL DEFAULT 0 COMMENT '是否默认分支：1-是、0-否',
    synced_at DATETIME DEFAULT NULL COMMENT '本次同步时间',
    is_delete TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除、1-已删除',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY
        (
         id
            ),
    UNIQUE KEY uk_repo_branch
        (
         repository_id,
         branch_name
            ),
    KEY idx_repo_default
        (
         repository_id,
         is_default
            ),
    KEY idx_is_delete
        (
         is_delete
            )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='Git仓库分支缓存';
