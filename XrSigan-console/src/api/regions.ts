import type { PageResult } from '@/types/admin'
import { requestData } from '@/utils/request'

export interface AdminRegion {
  id: number
  code: string
  name: string
}

export function fetchProvinces() {
  return requestData<AdminRegion[]>({
    url: '/api/v1/admin/regions/provinces',
    method: 'GET',
  })
}

export function fetchCities(provinceCode: string) {
  return requestData<AdminRegion[]>({
    url: '/api/v1/admin/regions/cities',
    method: 'GET',
    params: { provinceCode },
  })
}

export function fetchDistricts(params: {
  cityCode?: string
  keyword?: string
  page?: number
  size?: number
}) {
  return requestData<PageResult<AdminRegion>>({
    url: '/api/v1/admin/regions/districts',
    method: 'GET',
    params,
  })
}
