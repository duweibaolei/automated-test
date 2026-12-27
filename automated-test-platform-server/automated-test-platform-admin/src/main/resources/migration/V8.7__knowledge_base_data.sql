-- Flyway V8.7：知识库域初始化数据

-- 7.1 字典类型（knowledge_source_type、knowledge_doc_status）
INSERT IGNORE INTO `sys_dict_type` (`id`, `dict_type`, `dict_name`, `description`, `status`, `created_by`, `is_delete`)
VALUES (25, 'knowledge_source_type', '知识来源类型', '知识库文档的来源: 手动录入/文件上传/链接/用例/缺陷/项目文档', 1,
        NULL, 0),
       (26, 'knowledge_doc_status', '知识文档状态', '知识库文档的入库状态', 1, NULL, 0);

-- 7.2 字典数据
INSERT IGNORE INTO `sys_dict_data` (`id`, `dict_type`, `dict_label`, `dict_value`, `sort_order`, `css_class`,
                                    `description`, `status`, `created_by`, `is_delete`)
VALUES (92, 'knowledge_source_type', '手动录入', 'manual', 1, 'tag-green', NULL, 1, NULL, 0),
       (93, 'knowledge_source_type', '文件上传', 'upload', 2, 'tag-blue', NULL, 1, NULL, 0),
       (94, 'knowledge_source_type', '链接抓取', 'url', 3, 'tag-blue', NULL, 1, NULL, 0),
       (95, 'knowledge_source_type', '用例沉淀', 'case', 4, 'tag-orange', NULL, 1, NULL, 0),
       (96, 'knowledge_source_type', '缺陷沉淀', 'defect', 5, 'tag-red', NULL, 1, NULL, 0),
       (97, 'knowledge_source_type', '项目文档', 'doc', 6, 'tag-gray', NULL, 1, NULL, 0),
       (98, 'knowledge_doc_status', '待处理', 'pending', 1, 'tag-gray', NULL, 1, NULL, 0),
       (99, 'knowledge_doc_status', '处理中', 'processing', 2, 'tag-blue', NULL, 1, NULL, 0),
       (100, 'knowledge_doc_status', '就绪', 'ready', 3, 'tag-green', NULL, 1, NULL, 0),
       (101, 'knowledge_doc_status', '失败', 'failed', 4, 'tag-red', NULL, 1, NULL, 0);

-- 7.3 权限
INSERT IGNORE INTO `sys_permission` (`id`, `permission_code`, `permission_name`, `resource_type`, `parent_id`,
                                     `sort_order`, `status`, `is_delete`)
VALUES (36, 'test:knowledge', '知识库管理', 'menu', NULL, 12, 1, 0),
       (37, 'test:knowledge:read', '知识库查看', 'api', 36, 1, 1, 0),
       (38, 'test:knowledge:write', '知识库维护', 'api', 36, 2, 1, 0),
       (39, 'test:knowledge:search', '知识库检索', 'api', 36, 3, 1, 0);

-- 7.4 角色权限关联
INSERT IGNORE INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `is_delete`)
VALUES (36, 1, 36, 0),
       (37, 1, 37, 0),
       (38, 1, 38, 0),
       (39, 1, 39, 0);
