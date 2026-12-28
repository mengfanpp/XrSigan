-- ============================================
-- 删除 CMS 模块相关表与配置（可选清理）
-- 关闭 app.cms.enabled 后如需清理数据库可执行本脚本
-- ============================================

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS cms_banners;
DROP TABLE IF EXISTS cms_articles;
DROP TABLE IF EXISTS cms_links;
DROP TABLE IF EXISTS cms_faqs;
DROP TABLE IF EXISTS cms_pages;
DROP TABLE IF EXISTS cms_menu_items;
DROP TABLE IF EXISTS cms_menus;

DELETE FROM system_configs WHERE config_key LIKE 'cms.site.%';

-- 清理 CMS 权限（若曾启用过）
DELETE rp FROM role_permissions rp
INNER JOIN permissions p ON p.id = rp.permission_id
WHERE p.resource LIKE 'cms-%';

DELETE FROM permissions WHERE resource LIKE 'cms-%';

SET FOREIGN_KEY_CHECKS = 1;
