// Gateway calls. Server-only: API_URL is not exposed to the browser and the gateway has no CORS.
import { cache } from 'react'
import type { Brand, CategoryItem, ProductDetail, ProductPage } from './catalog'

const API_URL = process.env.API_URL ?? 'http://localhost:8000'

// `data` of the response, or null on 404. Any other failure throws.
async function get<T>(path: string, init: RequestInit): Promise<T | null> {
  const res = await fetch(`${API_URL}${path}`, { ...init, signal: AbortSignal.timeout(3000) })
  if (res.status === 404) return null
  if (!res.ok) throw new Error(`GET ${path} failed: ${res.status}`)
  return (await res.json()).data
}

// cache(): one request per render for generateMetadata, layout and page (fetch calls with a signal are not deduplicated).
export const fetchCategoryTree = cache(async () => {
  // revalidate: '/' and the 404 page are prerendered, so an uncached fetch would freeze the build-time list (or the fallback).
  const data = await get<{ items: CategoryItem[] }>('/categories', { next: { revalidate: 60 } })
  if (!data) throw new Error('GET /categories failed: 404')
  return data.items
})

export const fetchBrands = cache(async () => {
  const data = await get<{ items: Brand[] }>('/brands', { next: { revalidate: 60 } })
  if (!data) throw new Error('GET /brands failed: 404')
  return data.items
})

const fetchProducts = (path: string, sort: string, page: number) => get<ProductPage>(`${path}/products?sort=${sort}&page=${page}`, { cache: 'no-store' })
export const fetchCategoryProducts = (id: number, sort: string, page: number) => fetchProducts(`/categories/${id}`, sort, page)
export const fetchBrandProducts = (id: number, sort: string, page: number) => fetchProducts(`/brands/${id}`, sort, page)

export const fetchProduct = cache((id: number) => get<ProductDetail>(`/products/${id}`, { cache: 'no-store' }))
