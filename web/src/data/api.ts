// Gateway calls. Server-only: API_URL is not exposed to the browser and the gateway has no CORS.
import { cache } from 'react'
import type { Brand, CategoryItem, ProductDetail, ProductPage } from './catalog'

const API_URL = process.env.API_URL ?? 'http://localhost:8000'

// `data` of the response, or null on 404 (or the given statuses). Any other failure throws.
async function get<T>(path: string, init: RequestInit, nullOn = [404]): Promise<T | null> {
  const res = await fetch(`${API_URL}${path}`, { ...init, signal: AbortSignal.timeout(3000) })
  if (nullOn.includes(res.status)) return null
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

// The response body: `data` on success, otherwise an error `code`. UNAVAILABLE: no usable answer from the gateway.
async function post<T>(path: string, body: object): Promise<{ code: string; data?: T }> {
  try {
    const res = await fetch(`${API_URL}${path}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body),
      cache: 'no-store',
      signal: AbortSignal.timeout(10000),
    })
    return await res.json()
  } catch {
    return { code: 'UNAVAILABLE' }
  }
}

type AccessToken = { accessToken: string; expiresIn: number }

export const postMember = (name: string, email: string, password: string) => post('/members', { name, email, password })
export const postLogin = (email: string, password: string) => post<AccessToken & { refreshToken: string }>('/auth/login', { email, password })
export const postRefresh = (refreshToken: string) => post<AccessToken>('/auth/refresh', { refreshToken })

// null: the token is rejected (401) or its member has withdrawn (404).
export const fetchMember = (accessToken: string) =>
  get<{ name: string; email: string }>('/members/me', { headers: { Authorization: `Bearer ${accessToken}` }, cache: 'no-store' }, [401, 404])
