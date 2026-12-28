-- ============================================
-- 删除 CMS 模块相关表与配置（可选清理）
-- 关闭 app.cms.enabled 后如需清理数据库可执行本脚本
-- ============================================

DROP TABLE IF EXISTS cms_banners CASCADE;
DROP TABLE IF EXISTS cms_articles CASCADE;
DROP TABLE IF EXISTS cms_links CASCADE;
DROP TABLE IF EXISTS cms_faqs CASCADE;
DROP TABLE IF EXISTS cms_pages CASCADE;
DROP TABLE IF EXISTS cms_menu_items CASCADE;
DROP TABLE IF EXISTS cms_menus CASCADE;

DELETE FROM system_configs WHERE config_key LIKE 'cms.site.%';

DELETE FROM role_permissions
WHERE permission_id IN (
    SELECT id FROM permissions WHERE resource LIKE 'cms-%'
);

DELETE FROM permissions WHERE resource LIKE 'cms-%';
