/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_API_BASE_URL?: string
  /** 官网预览地址；本地默认 http://localhost:8088/ */
  readonly VITE_PORTAL_URL?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}

import 'axios'

declare module 'axios' {
  export interface AxiosRequestConfig {
    /** 不附带 Authorization，用于 login / refresh */
    skipAuth?: boolean
  }
}
