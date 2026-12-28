import type { GlobalThemeOverrides } from 'naive-ui'

/** 管理端主题：偏中性灰蓝，避开常见 AI 紫系默认审美 */
export const themeOverrides: GlobalThemeOverrides = {
  common: {
    primaryColor: '#2563eb',
    primaryColorHover: '#3b82f6',
    primaryColorPressed: '#1d4ed8',
    primaryColorSuppl: '#3b82f6',
    borderRadius: '6px',
    fontFamily:
      "v-sans, system-ui, -apple-system, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif",
  },
  Button: {
    borderRadiusMedium: '6px',
  },
  Card: {
    borderRadius: '8px',
  },
}
