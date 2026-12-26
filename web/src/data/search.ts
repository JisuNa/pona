// Mock search until the API exists, and the "Discover something new" row of the 404 page.
import { cards, collectionProducts, withCategories, type FacetGroup } from './collections'
import type { Product } from './types'

const catalogProducts = cards(24, 211)
export const notFoundProducts = cards(4, 241).map((p) => ({ ...p, rating: undefined, reviewCount: undefined })) // cards without reviews

// Mock index: every product in the local collection and search data (id ranges do not overlap).
export const pool = [...collectionProducts, ...catalogProducts, ...notFoundProducts]

// No query returns the first page of the catalogue; a query searches the mock index by vendor and title.
export function search(q: string): { products: Product[]; count: number; titleCount: number; facets?: FacetGroup[] } {
  const t = q.trim().toLowerCase()
  if (!t) return { products: catalogProducts, count: 240, titleCount: 240, facets: withCategories }
  const products = pool.filter((p) => p.vendor.toLowerCase().includes(t) || p.title.toLowerCase().includes(t))
  return { products, count: products.length, titleCount: products.length }
}
