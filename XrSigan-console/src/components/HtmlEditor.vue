<script setup lang="ts">
import { computed } from 'vue'
import Editor from '@tinymce/tinymce-vue'

import 'tinymce/tinymce'
import 'tinymce/icons/default/icons.min.js'
import 'tinymce/themes/silver/theme.min.js'
import 'tinymce/models/dom/model.min.js'
import 'tinymce/plugins/lists'
import 'tinymce/plugins/link'
import 'tinymce/plugins/table'
import 'tinymce/plugins/code'
import 'tinymce/plugins/image'
import 'tinymce/plugins/preview'
import 'tinymce/plugins/fullscreen'
/** 用 Resource.add 注册到 iframe，勿直接 import *.css，否则会污染全局 body margin */
import 'tinymce/skins/ui/oxide/skin.js'
import 'tinymce/skins/ui/oxide/content.js'
import 'tinymce/skins/content/default/content.js'

const props = withDefaults(
  defineProps<{
    modelValue: string
    height?: number
    disabled?: boolean
  }>(),
  {
    height: 400,
    disabled: false,
  },
)

const emit = defineEmits<{
  'update:modelValue': [value: string]
}>()

const base = import.meta.env.BASE_URL.endsWith('/')
  ? import.meta.env.BASE_URL
  : `${import.meta.env.BASE_URL}/`
const langUrl = `${base}tinymce/langs/zh_CN.js`

const init = computed(() => ({
  license_key: 'gpl',
  language: 'zh_CN',
  language_url: langUrl,
  height: props.height,
  menubar: false,
  branding: false,
  promotion: false,
  statusbar: true,
  resize: true,
  plugins: 'lists link image table code preview fullscreen',
  toolbar:
    'undo redo | blocks | bold italic underline | forecolor backcolor | alignleft aligncenter alignright | bullist numlist | link image table | removeformat | code preview fullscreen',
}))
</script>

<template>
  <div class="html-editor w-full overflow-hidden rounded-lg border border-slate-200 bg-white">
    <Editor
      :model-value="modelValue"
      :init="init"
      :disabled="disabled"
      license-key="gpl"
      @update:model-value="emit('update:modelValue', $event)"
    />
  </div>
</template>

<style scoped>
.html-editor :deep(.tox-tinymce) {
  border: none !important;
  border-radius: 0 !important;
}
.html-editor :deep(.tox-editor-header) {
  box-shadow: none !important;
  border-bottom: 1px solid #e2e8f0 !important;
}
</style>
