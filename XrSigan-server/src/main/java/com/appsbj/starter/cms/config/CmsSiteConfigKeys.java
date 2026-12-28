package com.appsbj.starter.cms.config;

/**
 * CMS 站点设置在 system_configs 中的键名（value_type = JSON）。
 */
public final class CmsSiteConfigKeys {

    /** 站点基础信息：名称、URL、Logo、标语、公司名 */
    public static final String BASIC = "cms.site.basic";

    /** 联系方式：电话、邮箱、地址、微信、地图 */
    public static final String CONTACT = "cms.site.contact";

    /** SEO 与分析：默认 meta、OG 图、统计代码 */
    public static final String SEO = "cms.site.seo";

    /** 页脚法律信息：版权年份、ICP、公安备案 */
    public static final String LEGAL = "cms.site.legal";

    private CmsSiteConfigKeys() {}
}
