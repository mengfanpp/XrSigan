-- ============================================
-- CMS 模块初始化（可选，app.cms.enabled=true 时使用）
-- 在已执行 init_starter.sql 的基础上额外执行本脚本
-- ============================================

-- ============================================
-- 8. CMS 模块（br_cms）— 站点设置存 system_configs JSON，见 cms.site.* 键
-- ============================================

INSERT INTO system_configs (id, config_key, config_value, description, value_type, status, created_at, updated_at)
SELECT UUID(), 'cms.site.basic',
       '{"siteName":"示例科技有限公司","siteUrl":"http://localhost:8086","logoUrl":"","slogan":"专注行业数字化解决方案","companyName":"示例科技有限公司"}',
       'CMS站点基础信息', 'JSON', 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM system_configs WHERE config_key = 'cms.site.basic');

INSERT INTO system_configs (id, config_key, config_value, description, value_type, status, created_at, updated_at)
SELECT UUID(), 'cms.site.contact',
       '{"contactPhone":"400-000-0000","contactEmail":"contact@example.com","contactAddress":"北京市朝阳区示例路 100 号","contactWechat":"","mapEmbedUrl":""}',
       'CMS联系方式', 'JSON', 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM system_configs WHERE config_key = 'cms.site.contact');

INSERT INTO system_configs (id, config_key, config_value, description, value_type, status, created_at, updated_at)
SELECT UUID(), 'cms.site.seo',
       '{"defaultSeoTitle":"示例科技有限公司 - 企业官网","defaultSeoDescription":"示例科技有限公司官方网站，提供产品介绍、解决方案与企业资讯。","defaultSeoKeywords":"示例科技,企业官网,数字化,解决方案","defaultOgImage":"","analyticsCode":""}',
       'CMS默认SEO与分析代码', 'JSON', 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM system_configs WHERE config_key = 'cms.site.seo');

INSERT INTO system_configs (id, config_key, config_value, description, value_type, status, created_at, updated_at)
SELECT UUID(), 'cms.site.legal',
       '{"copyrightStartYear":2014,"copyrightEndYear":2025,"icpNumber":"京ICP备00000000号","icpLink":"https://beian.miit.gov.cn/","policeRecord":"","policeLink":""}',
       'CMS版权与备案信息', 'JSON', 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM system_configs WHERE config_key = 'cms.site.legal');

CREATE TABLE IF NOT EXISTS cms_menus (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='CMS菜单';

CREATE TABLE IF NOT EXISTS cms_menu_items (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    menu_id CHAR(36) NOT NULL,
    parent_id CHAR(36),
    title VARCHAR(100) NOT NULL,
    url_type VARCHAR(20) NOT NULL DEFAULT 'internal',
    url VARCHAR(500) NOT NULL,
    target VARCHAR(20) DEFAULT '_self',
    sort_order INT NOT NULL DEFAULT 0,
    visible TINYINT(1) NOT NULL DEFAULT 1,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cms_menu_items_menu FOREIGN KEY (menu_id) REFERENCES cms_menus (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='CMS菜单项';

CREATE TABLE IF NOT EXISTS cms_pages (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    slug VARCHAR(100) NOT NULL UNIQUE,
    title VARCHAR(200) NOT NULL,
    content LONGTEXT NOT NULL,
    page_type VARCHAR(20) NOT NULL DEFAULT 'custom',
    sort_order INT NOT NULL DEFAULT 0,
    seo_title VARCHAR(200),
    seo_description VARCHAR(500),
    seo_keywords VARCHAR(500),
    og_image VARCHAR(500),
    no_index TINYINT(1) NOT NULL DEFAULT 0,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='CMS单页';

CREATE TABLE IF NOT EXISTS cms_faqs (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    question VARCHAR(500) NOT NULL,
    answer LONGTEXT NOT NULL,
    category VARCHAR(100),
    sort_order INT NOT NULL DEFAULT 0,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='CMS常见问题';

CREATE TABLE IF NOT EXISTS cms_links (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    name VARCHAR(100) NOT NULL,
    url VARCHAR(500) NOT NULL,
    logo_url VARCHAR(500),
    description VARCHAR(500),
    sort_order INT NOT NULL DEFAULT 0,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='CMS友情链接';

CREATE TABLE IF NOT EXISTS cms_articles (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    slug VARCHAR(100) NOT NULL UNIQUE,
    title VARCHAR(200) NOT NULL,
    summary VARCHAR(500),
    content LONGTEXT NOT NULL,
    cover_image_url VARCHAR(500),
    category VARCHAR(20) NOT NULL DEFAULT 'news',
    author VARCHAR(100),
    published_at DATETIME,
    sort_order INT NOT NULL DEFAULT 0,
    seo_title VARCHAR(200),
    seo_description VARCHAR(500),
    seo_keywords VARCHAR(500),
    og_image VARCHAR(500),
    no_index TINYINT(1) NOT NULL DEFAULT 0,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='CMS文章';

CREATE TABLE IF NOT EXISTS cms_banners (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    title VARCHAR(200),
    image_url VARCHAR(500) NOT NULL,
    link_url VARCHAR(500),
    link_target VARCHAR(20) NOT NULL DEFAULT '_self',
    position VARCHAR(50) NOT NULL DEFAULT 'home',
    sort_order INT NOT NULL DEFAULT 0,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='CMS Banner';

CREATE TABLE IF NOT EXISTS stored_files (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    original_name VARCHAR(255) NOT NULL,
    stored_path VARCHAR(500) NOT NULL,
    public_url VARCHAR(1000) NOT NULL,
    content_type VARCHAR(100),
    file_size BIGINT NOT NULL,
    category VARCHAR(20) NOT NULL DEFAULT 'other',
    storage_type VARCHAR(20) NOT NULL DEFAULT 'local',
    biz_module VARCHAR(50),
    uploaded_by VARCHAR(100),
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='上传文件台账';

SELECT 'MySQL database initialization completed successfully!' AS message;
