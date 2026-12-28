import { requestData } from '@/utils/request'
import { uploadCmsImage } from '@/api/cmsBanners'

export interface CmsSiteSettings {
  siteName: string
  siteUrl?: string
  logoUrl?: string
  slogan?: string
  companyName?: string
  copyrightStartYear?: number | null
  copyrightEndYear?: number | null
  icpNumber?: string
  icpLink?: string
  policeRecord?: string
  policeLink?: string
  contactPhone?: string
  contactEmail?: string
  contactAddress?: string
  contactWechat?: string
  mapEmbedUrl?: string
  defaultSeoTitle?: string
  defaultSeoDescription?: string
  defaultSeoKeywords?: string
  defaultOgImage?: string
  analyticsCode?: string
  googleAnalyticsId?: string
  baiduSiteVerification?: string
  so360SiteVerification?: string
  seoAuthor?: string
  defaultRobots?: string
  contentLanguage?: string
}

export function fetchCmsSiteSettings() {
  return requestData<CmsSiteSettings>({
    url: '/api/v1/admin/cms/site-settings',
    method: 'GET',
  })
}

export function saveCmsSiteSettings(data: CmsSiteSettings) {
  return requestData<CmsSiteSettings>({
    url: '/api/v1/admin/cms/site-settings',
    method: 'PUT',
    data,
  })
}

export { uploadCmsImage }
