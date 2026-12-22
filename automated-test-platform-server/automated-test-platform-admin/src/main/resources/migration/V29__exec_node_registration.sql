-- Flyway V29：执行节点登记
--
-- 节点启动后按心跳中的 node_name 匹配 exec_node 记录，未预先登记的节点心跳会被忽略且不会被派发任务；
-- 本脚本按本机主机名登记默认执行节点，与节点未设置 EXEC_NODE_ID 时的默认值一致；
-- 自定义 EXEC_NODE_ID 时需在节点管理页面另行登记同名记录。
-- 可重复执行：存在同名活动节点时更新配置并刷新心跳，不存在时按保留区段主键插入

-- ================================================================
-- 存在同名活动节点时更新配置并刷新心跳
-- ================================================================
UPDATE exec_node
SET node_host='127.0.0.1',
    node_port=4444,
    browser_types='chromium',
    max_concurrent=2,
    status='healthy',
    last_heartbeat=CURRENT_TIMESTAMP,
    updated_at=CURRENT_TIMESTAMP
WHERE node_name = @@hostname
  AND is_delete = 0;

-- ================================================================
-- 不存在同名活动节点时按保留区段主键插入
-- 主键使用保留区段 900000000000001001，避免与雪花 ID 冲突
-- ================================================================
INSERT INTO exec_node(id, node_name, node_host, node_port, browser_types, max_concurrent, status, last_heartbeat,
                      is_delete)
SELECT 900000000000001001,
       @@hostname,
       '127.0.0.1',
       4444,
       'chromium',
       2,
       'healthy',
       CURRENT_TIMESTAMP,
       0
FROM DUAL
WHERE NOT EXISTS(SELECT 1 FROM exec_node WHERE node_name = @@hostname AND is_delete = 0);
