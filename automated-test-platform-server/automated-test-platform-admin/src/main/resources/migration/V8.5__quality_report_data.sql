-- Flyway V8.5：质量报表域初始化数据

-- 5.1 字典类型（report_type、report_status、failure_reason、defect_severity、defect_status）
INSERT IGNORE INTO `sys_dict_type` (`id`, `dict_type`, `dict_name`, `description`, `status`, `created_by`, `is_delete`)
VALUES (15, 'report_type', '报告类型', '测试报告的分类', 1, NULL, 0),
       (16, 'report_status', '报告状态', '测试报告的发布状态', 1, NULL, 0),
       (17, 'failure_reason', '失败原因', '手动标记的用例失败原因', 1, NULL, 0),
       (18, 'defect_severity', '缺陷严重程度', '缺陷的严重程度分级', 1, NULL, 0),
       (19, 'defect_status', '缺陷状态', '缺陷的处理状态', 1, NULL, 0);

-- 5.2 字典数据
INSERT IGNORE INTO `sys_dict_data` (`id`, `dict_type`, `dict_label`, `dict_value`, `sort_order`, `css_class`,
                                    `description`, `status`, `created_by`, `is_delete`)
VALUES (63, 'report_type', '任务报告', 'task', 1, NULL, NULL, 1, NULL, 0),
       (64, 'report_type', '链路分析报告', 'link', 2, NULL, NULL, 1, NULL, 0),
       (65, 'report_type', '变更质量报告', 'change', 3, NULL, NULL, 1, NULL, 0),
       (66, 'report_status', '草稿', 'draft', 1, 'tag-gray', NULL, 1, NULL, 0),
       (67, 'report_status', '已发布', 'published', 2, 'tag-green', NULL, 1, NULL, 0),
       (68, 'failure_reason', '业务缺陷', 'bug', 1, 'tag-red', NULL, 1, NULL, 0),
       (69, 'failure_reason', '用例失效', 'flaky', 2, 'tag-orange', NULL, 1, NULL, 0),
       (70, 'failure_reason', '环境问题', 'env', 3, 'tag-gray', NULL, 1, NULL, 0),
       (71, 'defect_severity', '严重', 'critical', 1, 'tag-red', NULL, 1, NULL, 0),
       (72, 'defect_severity', '主要', 'major', 2, 'tag-orange', NULL, 1, NULL, 0),
       (73, 'defect_severity', '次要', 'minor', 3, 'tag-blue', NULL, 1, NULL, 0),
       (74, 'defect_status', '待处理', 'open', 1, 'tag-red', NULL, 1, NULL, 0),
       (75, 'defect_status', '已解决', 'resolved', 2, 'tag-orange', NULL, 1, NULL, 0),
       (76, 'defect_status', '已关闭', 'closed', 3, 'tag-green', NULL, 1, NULL, 0),
       (154, 'defect_status', '重新打开', 'reopened', 4, 'tag-red', NULL, 1, NULL, 0),
       (155, 'defect_status', '延期处理', 'deferred', 5, 'tag-orange', NULL, 1, NULL, 0),
       (156, 'defect_status', '不予处理', 'wont_fix', 6, 'tag-gray', NULL, 1, NULL, 0),
       (157, 'defect_severity', '轻微', 'trivial', 4, 'tag-gray', NULL, 1, NULL, 0);

-- 5.3 权限
INSERT IGNORE INTO `sys_permission` (`id`, `permission_code`, `permission_name`, `resource_type`, `parent_id`,
                                     `sort_order`, `status`, `is_delete`)
VALUES (25, 'test:report', '报告管理', 'menu', NULL, 9, 1, 0),
       (26, 'test:report:read', '报告查看', 'api', 25, 1, 1, 0),
       (27, 'test:report:write', '报告维护', 'api', 25, 2, 1, 0);

-- 5.4 角色权限关联
INSERT IGNORE INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `is_delete`)
VALUES (25, 1, 25, 0),
       (26, 1, 26, 0),
       (27, 1, 27, 0);
