-- 字典与变更分析状态对齐枚举，并补变更分析权限码（TD-074 / TD-075 / TD-092）

ALTER TABLE change_analysis
    MODIFY COLUMN status VARCHAR (16) NOT NULL DEFAULT 'pending'
    COMMENT '状态：pending/running/completed/failed';

UPDATE sys_dict_data
SET sort_order = 2
WHERE id = 10
  AND dict_type = 'analysis_status';
UPDATE sys_dict_data
SET sort_order = 3
WHERE id = 11
  AND dict_type = 'analysis_status';
UPDATE sys_dict_data
SET sort_order = 4
WHERE id = 12
  AND dict_type = 'analysis_status';

UPDATE sys_dict_data
SET sort_order = 1
WHERE id = 58
  AND dict_type = 'browser_type';
UPDATE sys_dict_data
SET sort_order = 2
WHERE id = 60
  AND dict_type = 'browser_type';
UPDATE sys_dict_data
SET sort_order = 3
WHERE id = 61
  AND dict_type = 'browser_type';
DELETE
FROM sys_dict_data
WHERE dict_type = 'browser_type'
  AND id IN (59, 62);

INSERT
IGNORE INTO sys_dict_data (id, dict_type, dict_label, dict_value, sort_order, css_class)
VALUES (102, 'analysis_status', '待执行', 'pending', 1, 'tag-gray'),
       (103, 'action_type', '页面刷新', 'reload', 9, NULL),
       (104, 'action_type', '浏览器后退', 'goBack', 10, NULL),
       (105, 'action_type', '浏览器前进', 'goForward', 11, NULL),
       (106, 'action_type', '双击', 'dblClick', 12, NULL),
       (107, 'action_type', '右键', 'rightClick', 13, NULL),
       (108, 'action_type', '输入文本', 'type', 14, NULL),
       (109, 'action_type', '清空输入', 'clear', 15, NULL),
       (110, 'action_type', '选择选项', 'selectOption', 16, NULL),
       (111, 'action_type', '勾选', 'check', 17, NULL),
       (112, 'action_type', '取消勾选', 'uncheck', 18, NULL),
       (113, 'action_type', '按键', 'pressKey', 19, NULL),
       (114, 'action_type', '快捷键', 'hotkey', 20, NULL),
       (115, 'action_type', '拖拽', 'dragAndDrop', 21, NULL),
       (116, 'action_type', '切换标签页', 'switchTab', 22, NULL),
       (117, 'action_type', '关闭标签页', 'closeTab', 23, NULL),
       (118, 'action_type', '切换框架', 'switchFrame', 24, NULL),
       (119, 'action_type', '等待元素', 'waitForElement', 25, NULL),
       (120, 'action_type', '上传文件', 'uploadFile', 26, NULL),
       (121, 'action_type', '下载文件', 'downloadFile', 27, NULL),
       (122, 'action_type', '执行脚本', 'executeScript', 28, NULL),
       (123, 'assert_type', '元素存在', 'exists', 6, NULL),
       (124, 'assert_type', '元素不存在', 'not_exists', 7, NULL),
       (125, 'assert_type', '元素隐藏', 'hidden', 8, NULL),
       (126, 'assert_type', '元素显示', 'displayed', 9, NULL),
       (127, 'assert_type', '元素启用', 'enabled', 10, NULL),
       (128, 'assert_type', '元素禁用', 'disabled', 11, NULL),
       (129, 'assert_type', '元素选中', 'selected', 12, NULL),
       (130, 'assert_type', '文本等于', 'text_equals', 13, NULL),
       (131, 'assert_type', '文本包含', 'text_contains', 14, NULL),
       (132, 'assert_type', '文本以...开头', 'text_starts_with', 15, NULL),
       (133, 'assert_type', '文本以...结尾', 'text_ends_with', 16, NULL),
       (134, 'assert_type', '拥有属性', 'has_attribute', 17, NULL),
       (135, 'assert_type', '属性等于', 'attribute_equals', 18, NULL),
       (136, 'assert_type', '拥有类名', 'has_class', 19, NULL),
       (137, 'assert_type', '值等于', 'value_equals', 20, NULL),
       (138, 'assert_type', '值完全匹配', 'value_match', 21, NULL),
       (139, 'assert_type', '拥有 CSS 属性', 'has_css_property', 22, NULL),
       (140, 'assert_type', 'URL 等于', 'url_equals', 23, NULL),
       (141, 'assert_type', 'URL 完全匹配', 'url_match', 24, NULL),
       (142, 'assert_type', '标题等于', 'title_equals', 25, NULL),
       (143, 'assert_type', '标题包含', 'title_contains', 26, NULL),
       (144, 'assert_type', '元素数量等于', 'element_count_equals', 27, NULL),
       (145, 'assert_type', '元素数量大于', 'element_count_greater_than', 28, NULL),
       (146, 'assert_type', '元素数量检查', 'count', 29, NULL),
       (147, 'assert_type', 'Cookie 存在', 'cookie_exists', 30, NULL),
       (148, 'assert_type', 'Cookie 等于', 'cookie_equals', 31, NULL),
       (149, 'locator_type', 'Class Name 属性', 'className', 6, NULL),
       (150, 'locator_type', 'Tag Name 属性', 'tagName', 7, NULL),
       (151, 'locator_type', '链接文本', 'linkText', 8, NULL),
       (152, 'locator_type', '部分链接文本', 'partialLinkText', 9, NULL),
       (153, 'case_status', '已发布', 'published', 5, 'tag-blue'),
       (154, 'defect_status', '重新打开', 'reopened', 4, 'tag-red'),
       (155, 'defect_status', '延期处理', 'deferred', 5, 'tag-orange'),
       (156, 'defect_status', '不予处理', 'wont_fix', 6, 'tag-gray'),
       (157, 'defect_severity', '轻微', 'trivial', 4, 'tag-gray'),
       (158, 'env_status', '启用', '1', 1, 'tag-green'),
       (159, 'env_status', '禁用', '0', 2, 'tag-gray');

INSERT
IGNORE INTO sys_permission (id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
VALUES (40, 'test:analysis', '变更分析', 'menu', NULL, 13, 1),
       (41, 'test:analysis:read', '变更分析查看', 'api', 40, 1, 1),
       (42, 'test:analysis:write', '变更分析维护', 'api', 40, 2, 1);

INSERT
IGNORE INTO sys_role_permission (id, role_id, permission_id)
VALUES (40, 1, 40),
       (41, 1, 41),
       (42, 1, 42);
