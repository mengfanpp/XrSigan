<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NInputNumber,
  NTabPane,
  NTabs,
  NUpload,
  useMessage,
  type UploadFileInfo,
} from 'naive-ui'
import { SaveOutline } from '@vicons/ionicons5'
import {
  fetchCmsSiteSettings,
  saveCmsSiteSettings,
  uploadCmsImage,
  type CmsSiteSettings,
} from '@/api/cmsSiteSettings'

const message = useMessage()
const loading = ref(false)
const saving = ref(false)
const activeTab = ref('basic')

const form = reactive<CmsSiteSettings>({
  siteName: '',
  siteUrl: '',
  logoUrl: '',
  slogan: '',
  companyName: '',
  copyrightStartYear: null,
  copyrightEndYear: null,
  icpNumber: '',
  icpLink: '',
  policeRecord: '',
  policeLink: '',
  contactPhone: '',
  contactEmail: '',
  contactAddress: '',
  contactWechat: '',
  mapEmbedUrl: '',
  defaultSeoTitle: '',
  defaultSeoDescription: '',
  defaultSeoKeywords: '',
  defaultOgImage: '',
  analyticsCode: '',
  googleAnalyticsId: '',
  baiduSiteVerification: '',
  so360SiteVerification: '',
  seoAuthor: '',
  defaultRobots: '',
  contentLanguage: '',
})

function apply(data: CmsSiteSettings) {
  form.siteName = data.siteName || ''
  form.siteUrl = data.siteUrl || ''
  form.logoUrl = data.logoUrl || ''
  form.slogan = data.slogan || ''
  form.companyName = data.companyName || ''
  form.copyrightStartYear = data.copyrightStartYear ?? null
  form.copyrightEndYear = data.copyrightEndYear ?? null
  form.icpNumber = data.icpNumber || ''
  form.icpLink = data.icpLink || ''
  form.policeRecord = data.policeRecord || ''
  form.policeLink = data.policeLink || ''
  form.contactPhone = data.contactPhone || ''
  form.contactEmail = data.contactEmail || ''
  form.contactAddress = data.contactAddress || ''
  form.contactWechat = data.contactWechat || ''
  form.mapEmbedUrl = data.mapEmbedUrl || ''
  form.defaultSeoTitle = data.defaultSeoTitle || ''
  form.defaultSeoDescription = data.defaultSeoDescription || ''
  form.defaultSeoKeywords = data.defaultSeoKeywords || ''
  form.defaultOgImage = data.defaultOgImage || ''
  form.analyticsCode = data.analyticsCode || ''
  form.googleAnalyticsId = data.googleAnalyticsId || ''
  form.baiduSiteVerification = data.baiduSiteVerification || ''
  form.so360SiteVerification = data.so360SiteVerification || ''
  form.seoAuthor = data.seoAuthor || ''
  form.defaultRobots = data.defaultRobots || ''
  form.contentLanguage = data.contentLanguage || ''
}

async function load() {
  loading.value = true
  try {
    apply(await fetchCmsSiteSettings())
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function onUploadLogo({ file }: { file: UploadFileInfo }) {
  if (!(file.file instanceof File)) return
  try {
    const res = await uploadCmsImage(file.file)
    form.logoUrl = res.url
    message.success('Logo 已上传')
  } catch (e) {
    message.error(e instanceof Error ? e.message : '上传失败')
  }
}

async function onUploadOg({ file }: { file: UploadFileInfo }) {
  if (!(file.file instanceof File)) return
  try {
    const res = await uploadCmsImage(file.file)
    form.defaultOgImage = res.url
    message.success('OG 图片已上传')
  } catch (e) {
    message.error(e instanceof Error ? e.message : '上传失败')
  }
}

async function onSubmit() {
  if (!form.siteName.trim()) {
    message.warning('请填写站点名称')
    activeTab.value = 'basic'
    return
  }
  saving.value = true
  try {
    const payload: CmsSiteSettings = {
      siteName: form.siteName.trim(),
      siteUrl: form.siteUrl?.trim() || undefined,
      logoUrl: form.logoUrl?.trim() || undefined,
      slogan: form.slogan?.trim() || undefined,
      companyName: form.companyName?.trim() || undefined,
      copyrightStartYear: form.copyrightStartYear ?? undefined,
      copyrightEndYear: form.copyrightEndYear ?? undefined,
      icpNumber: form.icpNumber?.trim() || undefined,
      icpLink: form.icpLink?.trim() || undefined,
      policeRecord: form.policeRecord?.trim() || undefined,
      policeLink: form.policeLink?.trim() || undefined,
      contactPhone: form.contactPhone?.trim() || undefined,
      contactEmail: form.contactEmail?.trim() || undefined,
      contactAddress: form.contactAddress?.trim() || undefined,
      contactWechat: form.contactWechat?.trim() || undefined,
      mapEmbedUrl: form.mapEmbedUrl?.trim() || undefined,
      defaultSeoTitle: form.defaultSeoTitle?.trim() || undefined,
      defaultSeoDescription: form.defaultSeoDescription?.trim() || undefined,
      defaultSeoKeywords: form.defaultSeoKeywords?.trim() || undefined,
      defaultOgImage: form.defaultOgImage?.trim() || undefined,
      analyticsCode: form.analyticsCode?.trim() || undefined,
      googleAnalyticsId: form.googleAnalyticsId?.trim() || undefined,
      baiduSiteVerification: form.baiduSiteVerification?.trim() || undefined,
      so360SiteVerification: form.so360SiteVerification?.trim() || undefined,
      seoAuthor: form.seoAuthor?.trim() || undefined,
      defaultRobots: form.defaultRobots?.trim() || undefined,
      contentLanguage: form.contentLanguage?.trim() || undefined,
    }
    apply(await saveCmsSiteSettings(payload))
    message.success('站点设置已保存')
  } catch (e) {
    message.error(e instanceof Error ? e.message : '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(() => void load())
</script>

<template>
  <div class="mx-auto w-full max-w-6xl">
    <NCard size="small" :loading="loading">
      <NTabs v-model:value="activeTab" type="line" animated>
        <NTabPane name="basic" tab="基本信息">
          <NForm label-placement="top" class="max-w-xl pt-2">
            <NFormItem label="站点名称" required>
              <NInput v-model:value="form.siteName" maxlength="200" placeholder="站点名称" />
            </NFormItem>
            <NFormItem label="站点 URL">
              <NInput v-model:value="form.siteUrl" placeholder="https://www.example.com" />
            </NFormItem>
            <NFormItem label="Logo URL">
              <div class="flex w-full flex-col gap-2">
                <NInput v-model:value="form.logoUrl" placeholder="图片 URL 或上传" />
                <div class="flex items-center gap-3">
                  <NUpload
                    :show-file-list="false"
                    :default-upload="false"
                    accept="image/*"
                    @change="({ file }) => onUploadLogo({ file })"
                  >
                    <NButton size="small">上传 Logo</NButton>
                  </NUpload>
                  <img
                    v-if="form.logoUrl"
                    :src="form.logoUrl"
                    alt="logo"
                    class="h-10 max-w-[160px] object-contain"
                  />
                </div>
              </div>
            </NFormItem>
            <NFormItem label="标语 / Slogan">
              <NInput v-model:value="form.slogan" placeholder="可选标语" />
            </NFormItem>
          </NForm>
        </NTabPane>

        <NTabPane name="contact" tab="联系方式">
          <NForm label-placement="top" class="max-w-xl pt-2">
            <div class="grid grid-cols-1 gap-x-4 md:grid-cols-2">
              <NFormItem label="电话">
                <NInput v-model:value="form.contactPhone" />
              </NFormItem>
              <NFormItem label="邮箱">
                <NInput v-model:value="form.contactEmail" />
              </NFormItem>
            </div>
            <NFormItem label="地址">
              <NInput v-model:value="form.contactAddress" />
            </NFormItem>
            <NFormItem label="微信">
              <NInput v-model:value="form.contactWechat" />
            </NFormItem>
            <NFormItem label="地图嵌入 URL（iframe src）">
              <NInput v-model:value="form.mapEmbedUrl" type="textarea" :rows="2" />
            </NFormItem>
          </NForm>
        </NTabPane>

        <NTabPane name="legal" tab="版权与备案">
          <NForm label-placement="top" class="max-w-xl pt-2">
            <NFormItem label="公司全称（版权显示）">
              <NInput v-model:value="form.companyName" placeholder="示例科技有限公司" />
            </NFormItem>
            <div class="grid grid-cols-1 gap-x-4 md:grid-cols-2">
              <NFormItem label="版权起始年">
                <NInputNumber
                  v-model:value="form.copyrightStartYear"
                  :min="1900"
                  :max="2100"
                  class="w-full"
                  placeholder="2014"
                />
              </NFormItem>
              <NFormItem label="版权结束年">
                <NInputNumber
                  v-model:value="form.copyrightEndYear"
                  :min="1900"
                  :max="2100"
                  class="w-full"
                  placeholder="2025"
                />
              </NFormItem>
            </div>
            <p class="mb-3 text-xs text-slate-500">页脚显示效果：Copyright © 公司名 2014-2025</p>
            <NFormItem label="ICP 备案号">
              <NInput v-model:value="form.icpNumber" placeholder="京ICP备00000000号" />
            </NFormItem>
            <NFormItem label="ICP 链接">
              <NInput v-model:value="form.icpLink" placeholder="https://beian.miit.gov.cn/" />
            </NFormItem>
            <NFormItem label="公安备案号">
              <NInput v-model:value="form.policeRecord" />
            </NFormItem>
            <NFormItem label="公安备案链接">
              <NInput v-model:value="form.policeLink" />
            </NFormItem>
          </NForm>
        </NTabPane>

        <NTabPane name="seo" tab="SEO 设置">
          <NForm label-placement="top" class="max-w-xl pt-2">
            <NFormItem label="默认 Title">
              <NInput v-model:value="form.defaultSeoTitle" />
            </NFormItem>
            <NFormItem label="默认 Description">
              <NInput v-model:value="form.defaultSeoDescription" type="textarea" :rows="3" />
            </NFormItem>
            <NFormItem label="默认 Keywords">
              <NInput v-model:value="form.defaultSeoKeywords" />
            </NFormItem>
            <NFormItem label="默认 OG 图片 URL">
              <div class="flex w-full flex-col gap-2">
                <NInput v-model:value="form.defaultOgImage" />
                <NUpload
                  :show-file-list="false"
                  :default-upload="false"
                  accept="image/*"
                  @change="({ file }) => onUploadOg({ file })"
                >
                  <NButton size="small">上传图片</NButton>
                </NUpload>
              </div>
            </NFormItem>
            <div class="grid grid-cols-1 gap-x-4 md:grid-cols-2">
              <NFormItem label="Author（作者）">
                <NInput v-model:value="form.seoAuthor" placeholder="站点或公司名称" />
              </NFormItem>
              <NFormItem label="Content-Language">
                <NInput v-model:value="form.contentLanguage" placeholder="zh" />
              </NFormItem>
            </div>
            <NFormItem label="Robots 默认指令">
              <NInput v-model:value="form.defaultRobots" placeholder="index, follow" />
              <template #feedback>
                单页勾选「禁止索引」时自动覆盖为 noindex,nofollow
              </template>
            </NFormItem>

            <div class="mb-2 mt-4 border-t border-slate-100 pt-4 text-sm font-medium text-slate-700">
              访问统计
            </div>
            <NFormItem label="Google Analytics 测量 ID">
              <NInput
                v-model:value="form.googleAnalyticsId"
                class="font-mono text-sm"
                placeholder="G-XXXXXXXXXX"
              />
              <template #feedback>
                填写后自动注入 Google tag (gtag.js)，无需粘贴完整 script
              </template>
            </NFormItem>
            <NFormItem label="其他统计代码">
              <NInput
                v-model:value="form.analyticsCode"
                type="textarea"
                :rows="4"
                class="font-mono text-sm"
                placeholder="粘贴百度统计、CNZZ 或 51.la 官方脚本"
              />
              <template #feedback>
                只接受上述厂商脚本，保存后按官方片段重建并注入门户
              </template>
            </NFormItem>

            <div class="mb-2 mt-4 border-t border-slate-100 pt-4 text-sm font-medium text-slate-700">
              搜索引擎站长验证
            </div>
            <p class="mb-3 text-xs text-slate-500">
              填写各平台 verification 验证码，保存后输出到前台 head 的 meta 标签。
            </p>
            <NFormItem label="百度站长验证码">
              <NInput
                v-model:value="form.baiduSiteVerification"
                class="font-mono text-sm"
                placeholder="baidu-site-verification 的 content 值"
              />
            </NFormItem>
            <NFormItem label="360 站长验证码">
              <NInput
                v-model:value="form.so360SiteVerification"
                class="font-mono text-sm"
                placeholder="360-site-verification 的 content 值"
              />
            </NFormItem>
          </NForm>
        </NTabPane>
      </NTabs>

      <div class="mt-4 flex justify-end gap-2 border-t border-slate-100 pt-4">
        <NButton type="primary" :loading="saving" @click="onSubmit">
          <template #icon><NIcon><SaveOutline /></NIcon></template>
          保存
        </NButton>
      </div>
    </NCard>
  </div>
</template>
