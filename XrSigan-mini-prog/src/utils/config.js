let baseUrl = import.meta.env.VITE_API_BASE_URL || ''
// #ifdef MP-WEIXIN
baseUrl = import.meta.env.VITE_MP_API_BASE_URL || ''
// #endif

export const API_BASE_URL = baseUrl.replace(/\/+$/, '')
export const IS_DEV = import.meta.env.DEV
export const DEFAULT_APP_NAME = 'XrSigan'
