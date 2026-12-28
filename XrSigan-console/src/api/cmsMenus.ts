import { requestData } from '@/utils/request'

export interface CmsMenu {
  id: string
  code: string
  name: string
  description?: string
}

export interface CmsMenuItemNode {
  id: string
  parentId?: string | null
  title: string
  urlType: string
  url: string
  target?: string
  sortOrder?: number
  visible?: boolean
  children?: CmsMenuItemNode[]
}

export interface CmsMenuItemsPayload {
  menu: CmsMenu
  tree: CmsMenuItemNode[]
}

export interface CmsMenuItem {
  id: string
  menuId: string
  parentId?: string | null
  title: string
  urlType: string
  url: string
  target?: string
  sortOrder?: number
  visible?: boolean
}

export interface CmsMenuParentOption {
  id: string
  label: string
  depth: number
}

export type CmsMenuItemPayload = {
  title: string
  urlType: string
  url: string
  target?: string
  sortOrder?: number
  visible?: boolean
  parentId?: string | null
}

export type CmsMenuReorderEntry = {
  id: string
  parentId?: string | null
  sortOrder: number
}

export function fetchCmsMenus() {
  return requestData<CmsMenu[]>({ url: '/api/v1/admin/cms/menus', method: 'GET' })
}

export function fetchCmsMenuItems(menuId: string) {
  return requestData<CmsMenuItemsPayload>({
    url: `/api/v1/admin/cms/menus/${menuId}/items`,
    method: 'GET',
  })
}

export function fetchCmsMenuParentOptions(menuId: string, excludeItemId?: string) {
  return requestData<CmsMenuParentOption[]>({
    url: `/api/v1/admin/cms/menus/${menuId}/parent-options`,
    method: 'GET',
    params: excludeItemId ? { excludeItemId } : undefined,
  })
}

export function fetchCmsMenuItem(itemId: string) {
  return requestData<CmsMenuItem>({
    url: `/api/v1/admin/cms/menus/item/${itemId}`,
    method: 'GET',
  })
}

export function createCmsMenuItem(menuId: string, data: CmsMenuItemPayload) {
  return requestData<CmsMenuItem>({
    url: `/api/v1/admin/cms/menus/${menuId}/items`,
    method: 'POST',
    data,
  })
}

export function updateCmsMenuItem(itemId: string, data: CmsMenuItemPayload) {
  return requestData<CmsMenuItem>({
    url: `/api/v1/admin/cms/menus/item/${itemId}`,
    method: 'PUT',
    data,
  })
}

export function deleteCmsMenuItem(itemId: string) {
  return requestData<void>({
    url: `/api/v1/admin/cms/menus/item/${itemId}`,
    method: 'DELETE',
  })
}

export function reorderCmsMenuItems(menuId: string, items: CmsMenuReorderEntry[]) {
  return requestData<void>({
    url: `/api/v1/admin/cms/menus/${menuId}/items/reorder`,
    method: 'POST',
    data: { items },
  })
}
