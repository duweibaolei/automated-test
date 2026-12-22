-- Flyway V8：初始化数据
--
-- 全部使用 INSERT IGNORE，已存在的主键/唯一键行直接跳过，不覆盖已有数据
--
-- Flyway 保证本脚本只应用一次；存量库通过 baseline-version=8 跳过本版本
-- 存量库的旧 affected_type 字典值由 V9 的 8.8 段修正

-- ---- 字典类型 ----
INSERT
    IGNORE
INTO sys_dict_type(id, dict_type, dict_name, description)
VALUES (1, 'trigger_source', '触发来源', '数据来源方式: 自动触发/手动触发/定时触发'),
       (2, 'source_type', '资产来源', '用例/元素/链路的来源: auto/manual/hybrid/imported'),
       (3, 'risk_level', '风险等级', 'AI或手动评定的变更风险等级'),
       (4, 'analysis_status', '分析状态', '变更分析的执行状态'),
       (5, 'case_status', '用例状态', '测试用例的当前状态'),
       (6, 'case_priority', '用例优先级', '测试用例的优先级'),
       (7, 'action_type', '步骤动作类型', '用例步骤中的操作动作'),
       (8, 'assert_type', '断言类型', '用例步骤中的断言方式'),
       (9, 'locator_type', '元素定位类型', '页面元素的定位策略'),
       (10, 'scope_type', '影响范围类型', '变更影响范围的分类'),
       (11, 'affected_type', '受影响类型', '用例受变更影响的程度'),
       (12, 'task_status', '任务状态', '测试任务的执行状态'),
       (13, 'execution_status', '执行状态', '单条用例的执行结果'),
       (14, 'browser_type', '浏览器类型', '执行环境使用的浏览器'),
       (15, 'report_type', '报告类型', '测试报告的分类'),
       (16, 'report_status', '报告状态', '测试报告的发布状态'),
       (17, 'failure_reason', '失败原因', '手动标记的用例失败原因'),
       (18, 'defect_severity', '缺陷严重程度', '缺陷的严重程度分级'),
       (19, 'defect_status', '缺陷状态', '缺陷的处理状态'),
       (20, 'node_type', '链路节点类型', '业务链路节点的分类'),
       (21, 'node_status', '执行节点状态', 'Playwright执行节点的状态'),
       (22, 'credential_type', '仓库认证方式', 'Git仓库的认证方式'),
       (23, 'resource_type', '权限资源类型', '系统权限的资源分类'),
       (24, 'env_status', '环境状态', '测试环境的启用状态'),
       (25, 'knowledge_source_type', '知识来源类型', '知识库文档的来源: 手动录入/文件上传/链接/用例/缺陷/项目文档'),
       (26, 'knowledge_doc_status', '知识文档状态', '知识库文档的入库状态');

-- ---- 字典数据 ----
-- 触发来源 (1-3)
-- 资产来源 (4-6, 91)
-- 风险等级 (7-9)
-- 分析状态 (10-12)
-- 用例状态 (13-16)
-- 用例优先级 (17-19)
-- 步骤动作类型 (20-27)
-- 断言类型 (28-32)
-- 元素定位类型 (33-37)
-- 影响范围类型 (38-42)
-- 受影响类型 (43-45, 90)
-- 任务状态 (46-51)
-- 执行状态 (52-57)
-- 浏览器类型 (58-62)
-- 报告类型 (63-65)
-- 报告状态 (66-67)
-- 失败原因 (68-70)
-- 缺陷严重程度 (71-73)
-- 缺陷状态 (74-76)
-- 链路节点类型 (77-80)
-- 执行节点状态 (81-83)
-- 仓库认证方式 (84-86)
-- 权限资源类型 (87-89)
-- 受影响类型补充 （顺延编号，避免重排既有字典 ID）
-- 知识来源类型 (92-97)
-- 知识文档状态 (98-101)
INSERT
    IGNORE
INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
VALUES (1, 'trigger_source', 'Webhook自动触发', 'auto', 1, 'tag-blue'),
       (2, 'trigger_source', '手动触发', 'manual', 2, 'tag-green'),
       (3, 'trigger_source', '定时触发', 'scheduled', 3, 'tag-orange'),
       (4, 'source_type', '自动生成', 'auto', 1, 'tag-blue'),
       (5, 'source_type', '手动录入', 'manual', 2, 'tag-green'),
       (6, 'source_type', '混合修改', 'hybrid', 3, 'tag-orange'),
       (91, 'source_type', '外部导入', 'imported', 4, 'tag-blue'),
       (7, 'risk_level', '高风险', 'high', 1, 'tag-red'),
       (8, 'risk_level', '中风险', 'medium', 2, 'tag-orange'),
       (9, 'risk_level', '低风险', 'low', 3, 'tag-green'),
       (10, 'analysis_status', '分析中', 'running', 1, 'tag-blue'),
       (11, 'analysis_status', '已完成', 'completed', 2, 'tag-green'),
       (12, 'analysis_status', '失败', 'failed', 3, 'tag-red'),
       (13, 'case_status', '正常', 'active', 1, 'tag-green'),
       (14, 'case_status', '不稳定', 'unstable', 2, 'tag-orange'),
       (15, 'case_status', '失效', 'disabled', 3, 'tag-red'),
       (16, 'case_status', '草稿', 'draft', 4, 'tag-gray'),
       (17, 'case_priority', 'P0-最高', 'P0', 1, 'tag-red'),
       (18, 'case_priority', 'P1-较高', 'P1', 2, 'tag-orange'),
       (19, 'case_priority', 'P2-普通', 'P2', 3, 'tag-gray'),
       (20, 'action_type', '点击', 'click', 1, NULL),
       (21, 'action_type', '输入', 'fill', 2, NULL),
       (22, 'action_type', '选择', 'select', 3, NULL),
       (23, 'action_type', '等待', 'waitFor', 4, NULL),
       (24, 'action_type', '悬停', 'hover', 5, NULL),
       (25, 'action_type', '滚动', 'scroll', 6, NULL),
       (26, 'action_type', '导航', 'navigate', 7, NULL),
       (27, 'action_type', '断言', 'assert', 8, NULL),
       (28, 'assert_type', 'URL包含', 'url_contains', 1, NULL),
       (29, 'assert_type', '元素可见', 'visible', 2, NULL),
       (30, 'assert_type', '文本匹配', 'text_match', 3, NULL),
       (31, 'assert_type', '值包含', 'value_contains', 4, NULL),
       (32, 'assert_type', '属性校验', 'attribute', 5, NULL),
       (33, 'locator_type', 'CSS选择器', 'css', 1, NULL),
       (34, 'locator_type', 'XPath', 'xpath', 2, NULL),
       (35, 'locator_type', 'ID', 'id', 3, NULL),
       (36, 'locator_type', 'data-testid', 'data-testid', 4, NULL),
       (37, 'locator_type', 'name属性', 'name', 5, NULL),
       (38, 'scope_type', '前端页面', 'frontend_page', 1, NULL),
       (39, 'scope_type', '前端组件', 'frontend_component', 2, NULL),
       (40, 'scope_type', '后端接口', 'backend_api', 3, NULL),
       (41, 'scope_type', '后端服务', 'backend_service', 4, NULL),
       (42, 'scope_type', '数据库表', 'database_table', 5, NULL),
       (43, 'affected_type', '新增影响', 'added', 1, 'tag-blue'),
       (44, 'affected_type', '修改影响', 'modified', 2, 'tag-orange'),
       (45, 'affected_type', '删除影响', 'deleted', 3, 'tag-red'),
       (46, 'task_status', '待执行', 'pending', 1, 'tag-gray'),
       (47, 'task_status', '执行中', 'running', 2, 'tag-blue'),
       (48, 'task_status', '已暂停', 'paused', 3, 'tag-orange'),
       (49, 'task_status', '已完成', 'completed', 4, 'tag-green'),
       (50, 'task_status', '失败', 'failed', 5, 'tag-red'),
       (51, 'task_status', '已取消', 'cancelled', 6, 'tag-gray'),
       (52, 'execution_status', '待执行', 'pending', 1, 'tag-gray'),
       (53, 'execution_status', '执行中', 'running', 2, 'tag-blue'),
       (54, 'execution_status', '通过', 'passed', 3, 'tag-green'),
       (55, 'execution_status', '失败', 'failed', 4, 'tag-red'),
       (56, 'execution_status', '跳过', 'skipped', 5, 'tag-gray'),
       (57, 'execution_status', '错误', 'error', 6, 'tag-red'),
       (58, 'browser_type', 'Chromium', 'chromium', 1, NULL),
       (59, 'browser_type', 'Chrome', 'chrome', 2, NULL),
       (60, 'browser_type', 'Firefox', 'firefox', 3, NULL),
       (61, 'browser_type', 'WebKit', 'webkit', 4, NULL),
       (62, 'browser_type', 'Edge', 'edge', 5, NULL),
       (63, 'report_type', '任务报告', 'task', 1, NULL),
       (64, 'report_type', '链路分析报告', 'link', 2, NULL),
       (65, 'report_type', '变更质量报告', 'change', 3, NULL),
       (66, 'report_status', '草稿', 'draft', 1, 'tag-gray'),
       (67, 'report_status', '已发布', 'published', 2, 'tag-green'),
       (68, 'failure_reason', '业务缺陷', 'bug', 1, 'tag-red'),
       (69, 'failure_reason', '用例失效', 'flaky', 2, 'tag-orange'),
       (70, 'failure_reason', '环境问题', 'env', 3, 'tag-gray'),
       (71, 'defect_severity', '严重', 'critical', 1, 'tag-red'),
       (72, 'defect_severity', '主要', 'major', 2, 'tag-orange'),
       (73, 'defect_severity', '次要', 'minor', 3, 'tag-blue'),
       (74, 'defect_status', '待处理', 'open', 1, 'tag-red'),
       (75, 'defect_status', '已解决', 'resolved', 2, 'tag-orange'),
       (76, 'defect_status', '已关闭', 'closed', 3, 'tag-green'),
       (77, 'node_type', '前端页面', 'frontend_page', 1, NULL),
       (78, 'node_type', '后端接口', 'backend_api', 2, NULL),
       (79, 'node_type', '后端服务', 'backend_service', 3, NULL),
       (80, 'node_type', '数据库表', 'database_table', 4, NULL),
       (81, 'node_status', '健康', 'healthy', 1, 'tag-green'),
       (82, 'node_status', '离线', 'offline', 2, 'tag-red'),
       (83, 'node_status', '繁忙', 'busy', 3, 'tag-orange'),
       (84, 'credential_type', 'SSH密钥', 'ssh', 1, NULL),
       (85, 'credential_type', 'Access Token', 'token', 2, NULL),
       (86, 'credential_type', '账号密码', 'password', 3, NULL),
       (87, 'resource_type', '菜单', 'menu', 1, NULL),
       (88, 'resource_type', '按钮', 'button', 2, NULL),
       (89, 'resource_type', '接口', 'api', 3, NULL),
       (90, 'affected_type', '风险影响', 'risk_affected', 4, 'tag-orange'),
       (92, 'knowledge_source_type', '手动录入', 'manual', 1, 'tag-green'),
       (93, 'knowledge_source_type', '文件上传', 'upload', 2, 'tag-blue'),
       (94, 'knowledge_source_type', '链接抓取', 'url', 3, 'tag-blue'),
       (95, 'knowledge_source_type', '用例沉淀', 'case', 4, 'tag-orange'),
       (96, 'knowledge_source_type', '缺陷沉淀', 'defect', 5, 'tag-red'),
       (97, 'knowledge_source_type', '项目文档', 'doc', 6, 'tag-gray'),
       (98, 'knowledge_doc_status', '待处理', 'pending', 1, 'tag-gray'),
       (99, 'knowledge_doc_status', '处理中', 'processing', 2, 'tag-blue'),
       (100, 'knowledge_doc_status', '就绪', 'ready', 3, 'tag-green'),
       (101, 'knowledge_doc_status', '失败', 'failed', 4, 'tag-red');

-- ---- 系统用户 ----
-- 初始管理员账号：admin / admin123 （BCrypt 加密，首次登录后请立即修改密码）
INSERT
    IGNORE
INTO sys_user(id, username, password, real_name, email, status)
VALUES (1, 'admin', '$2a$10$zOKn4Xt11p3JQQ8.P9v9kOVX3wxo1klki7eEE469qgXCo11XioPd.', '系统管理员', 'admin@example.com',
        1);

-- ---- 系统角色 ----
INSERT
    IGNORE
INTO sys_role(id, role_code, role_name, description, status)
VALUES (1, 'admin', '超级管理员', '拥有全部系统权限', 1);

-- ---- 系统权限 ----
-- 两级结构：菜单(menu) 作为父节点，接口(api) 作为子节点，接口编码即方法级鉴权的权限标识
INSERT
    IGNORE
INTO sys_permission(id, permission_code, permission_name, resource_type, parent_id, sort_order, status)
VALUES (1, 'system:user', '用户管理', 'menu', NULL, 1, 1),
       (2, 'system:user:read', '用户查看', 'api', 1, 1, 1),
       (3, 'system:user:write', '用户维护', 'api', 1, 2, 1),
       (4, 'system:role', '角色管理', 'menu', NULL, 2, 1),
       (5, 'system:role:read', '角色查看', 'api', 4, 1, 1),
       (6, 'system:role:write', '角色维护', 'api', 4, 2, 1),
       (7, 'system:permission', '权限管理', 'menu', NULL, 3, 1),
       (8, 'system:permission:read', '权限查看', 'api', 7, 1, 1),
       (9, 'system:permission:write', '权限维护', 'api', 7, 2, 1),
       (10, 'system:env', '环境管理', 'menu', NULL, 4, 1),
       (11, 'system:env:read', '环境查看', 'api', 10, 1, 1),
       (12, 'system:env:write', '环境维护', 'api', 10, 2, 1),
       (13, 'system:dict', '字典管理', 'menu', NULL, 5, 1),
       (14, 'system:dict:read', '字典查看', 'api', 13, 1, 1),
       (15, 'system:dict:write', '字典维护', 'api', 13, 2, 1),
       (16, 'system:repo', '仓库管理', 'menu', NULL, 6, 1),
       (17, 'system:repo:read', '仓库查看', 'api', 16, 1, 1),
       (18, 'system:repo:write', '仓库维护', 'api', 16, 2, 1),
       (19, 'test:case', '用例管理', 'menu', NULL, 7, 1),
       (20, 'test:case:read', '用例查看', 'api', 19, 1, 1),
       (21, 'test:case:write', '用例维护', 'api', 19, 2, 1),
       (22, 'test:task', '任务管理', 'menu', NULL, 8, 1),
       (23, 'test:task:read', '任务查看', 'api', 22, 1, 1),
       (24, 'test:task:write', '任务维护', 'api', 22, 2, 1),
       (25, 'test:report', '报告管理', 'menu', NULL, 9, 1),
       (26, 'test:report:read', '报告查看', 'api', 25, 1, 1),
       (27, 'test:report:write', '报告维护', 'api', 25, 2, 1),
       (28, 'test:agent:read', 'Agent 编排查看', 'api', NULL, 1, 1),
       (29, 'test:agent:write', 'Agent 编排触发', 'api', NULL, 2, 1),
       (30, 'test:conversation', 'Agent 会话历史', 'menu', NULL, 10, 1),
       (31, 'test:conversation:read', '会话查看', 'api', 30, 1, 1),
       (32, 'test:conversation:detail', '会话详情', 'button', 30, 2, 1),
       (33, 'test:memory', 'Agent 记忆', 'menu', NULL, 11, 1),
       (34, 'test:memory:read', '记忆查看', 'api', 33, 1, 1),
       (35, 'test:memory:detail', '记忆详情', 'button', 33, 2, 1),
       (36, 'test:knowledge', '知识库管理', 'menu', NULL, 12, 1),
       (37, 'test:knowledge:read', '知识库查看', 'api', 36, 1, 1),
       (38, 'test:knowledge:write', '知识库维护', 'api', 36, 2, 1),
       (39, 'test:knowledge:search', '知识库检索', 'api', 36, 3, 1);

-- ---- 用户角色关联 ----
INSERT
    IGNORE
INTO sys_user_role(id, user_id, role_id)
VALUES (1, 1, 1);

-- ---- 角色权限关联 ----
INSERT
    IGNORE
INTO sys_role_permission(id, role_id, permission_id)
VALUES (1, 1, 1),
       (2, 1, 2),
       (3, 1, 3),
       (4, 1, 4),
       (5, 1, 5),
       (6, 1, 6),
       (7, 1, 7),
       (8, 1, 8),
       (9, 1, 9),
       (10, 1, 10),
       (11, 1, 11),
       (12, 1, 12),
       (13, 1, 13),
       (14, 1, 14),
       (15, 1, 15),
       (16, 1, 16),
       (17, 1, 17),
       (18, 1, 18),
       (19, 1, 19),
       (20, 1, 20),
       (21, 1, 21),
       (22, 1, 22),
       (23, 1, 23),
       (24, 1, 24),
       (25, 1, 25),
       (26, 1, 26),
       (27, 1, 27),
       (28, 1, 28),
       (29, 1, 29),
       (30, 1, 30),
       (31, 1, 31),
       (32, 1, 32),
       (33, 1, 33),
       (34, 1, 34),
       (35, 1, 35),
       (36, 1, 36),
       (37, 1, 37),
       (38, 1, 38),
       (39, 1, 39);
