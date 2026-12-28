import { h, type Component } from 'vue'
import { NButton, NIcon, NTooltip } from 'naive-ui'

/** 表格行操作：图标 + Tooltip（对齐旧版 SSR 管理端） */
export function tableActionIcon(opts: {
  title: string
  icon: Component
  onClick: () => void
  type?: 'primary' | 'error' | 'warning' | 'success' | 'info' | 'default'
}) {
  return h(
    NTooltip,
    { trigger: 'hover' },
    {
      trigger: () =>
        h(
          NButton,
          {
            size: 'tiny',
            quaternary: true,
            type: opts.type ?? 'primary',
            onClick: opts.onClick,
          },
          {
            icon: () => h(NIcon, { size: 18 }, { default: () => h(opts.icon) }),
          },
        ),
      default: () => opts.title,
    },
  )
}
