-- credential_type 字典补齐后端 CredentialType 枚举的缺失项（TD-462，对应升级脚本 8.55）
-- 背景：V23（8.50）已把 84～86 的取值改为 ssh_key/access_token/username_password，
-- 但枚举另有 signature_key、certificate、oauth2_client 三种类型在字典中缺失，
-- 依赖字典渲染认证方式下拉时页面不可选；按枚举补齐字典项 160～162
-- 可重复执行：INSERT IGNORE，按主键冲突跳过

INSERT
    IGNORE
INTO sys_dict_data(id, dict_type, dict_label, dict_value, sort_order, css_class)
VALUES (160, 'credential_type', '签名密钥对', 'signature_key', 4, NULL),
       (161, 'credential_type', '证书', 'certificate', 5, NULL),
       (162, 'credential_type', 'OAuth2 客户端凭据', 'oauth2_client', 6, NULL);
