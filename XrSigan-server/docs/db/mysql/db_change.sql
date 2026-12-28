-- by fd.meng @ 2026/07/13
INSERT INTO system_configs (id, config_key, config_value, description, value_type, status, created_at, updated_at)
SELECT UUID(), 'login.single.session.enabled', 'false', '单设备登录限制开关', 'BOOLEAN', 0, NOW(), NOW()
    WHERE NOT EXISTS (SELECT 1 FROM system_configs WHERE config_key = 'login.single.session.enabled');
