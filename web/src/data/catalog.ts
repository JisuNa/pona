// Catalogue types and pure helpers shared by server and client. The gateway calls are in api.ts.
import { placeholder } from './mock'
import type { CardProduct } from './types'

export type CategoryItem = { id: number; name: string; sortOrder: number; children: CategoryItem[] }
export type Brand = { id: number; name: string }
export type ProductSummary = { id: number; categoryId: number; brandId: number; brandName: string; name: string; imageUrl: string | null; price: number; soldOut: boolean }
export type ProductPage = { items: ProductSummary[]; page: number; size: number; totalElements: number; totalPages: number }
export type OptionGroup = { id: number; name: string; values: { id: number; name: string }[] }
export type Sku = { id: number; price: number; soldOut: boolean; optionValueIds: number[] }
export type ProductDetail = { id: number; categoryId: number; brandId: number; brandName: string; name: string; description: string | null; imageUrl: string | null; optionGroups: OptionGroup[]; skus: Sku[] }

// The only sorts the API supports; the first is its default.
export const productSorts: [string, string][] = [
  ['LATEST', 'Newest'],
  ['PRICE_ASC', 'Price: Low to High'],
  ['PRICE_DESC', 'Price: High to Low'],
]
export const isProductSort = (v: unknown): v is string => productSorts.some(([sort]) => sort === v)

// ?sort= of a page URL; anything the API does not support means the default.
export const toProductSort = (v: unknown) => (isProductSort(v) ? v : productSorts[0][0])

// Positive integer id from a URL segment, or null.
export const parseId = (v: string) => (/^[1-9]\d*$/.test(v) && Number.isSafeInteger(Number(v)) ? Number(v) : null)

export const categoryHref = (id: number) => `/categories/${id}`
export const brandHref = (id: number) => `/brands/${id}`

// For products without an image.
export const noImage = placeholder('No image', '#b8b8b8', 645, 775)

export const toCard = (p: ProductSummary): CardProduct => ({
  id: String(p.id),
  handle: String(p.id),
  vendor: p.brandName,
  title: p.name,
  image: p.imageUrl ?? noImage,
  aspectRatio: 645 / 775,
  price: p.price,
  currency: 'KRW',
  soldOut: p.soldOut,
  badge: p.soldOut ? 'Sold out' : undefined,
})

// Same rule as the list price: the cheapest SKU in stock, or the cheapest one when all are sold out.
export const defaultSku = (skus: Sku[]) => [...skus].sort((a, b) => Number(a.soldOut) - Number(b.soldOut) || a.price - b.price)[0]

// selected: one option value id per group. Undefined when that combination is not on sale.
export const findSku = (skus: Sku[], selected: number[]) => skus.find((s) => s.optionValueIds.every((id) => selected.includes(id)))
