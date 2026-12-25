// Generic mock data until the product API is wired in. Nothing here comes from a real store.
import type { Product } from './types'

// Solid-colour SVG with a centred label, as a data URI (no image hosting needed).
export const placeholder = (label: string, color: string, w: number, h: number) =>
  `data:image/svg+xml,${encodeURIComponent(
    `<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 ${w} ${h}"><rect width="100%" height="100%" fill="${color}"/><text x="50%" y="50%" fill="#fff" font-family="sans-serif" font-size="${Math.round(Math.min(w, h) / 8)}" text-anchor="middle" dominant-baseline="middle">${label}</text></svg>`,
  )}`

const COLORS = ['#c97b93', '#7b93c9', '#7bc9a4', '#c9a47b', '#a47bc9', '#93c97b']
const BRANDS = ['Brand A', 'Brand B', 'Brand C', 'Brand D']
const CATEGORIES = ['Serum', 'Cream', 'Liquid Toner', 'Cleansing Foam', 'Sheet Mask', 'Sun Lotion']

// Deterministic mock product cards: the same `start` always gives the same products, so ids stay unique per range.
export const mockProducts = (count: number, start = 1): Product[] =>
  Array.from({ length: count }, (_, i) => {
    const n = start + i
    const category = CATEGORIES[n % CATEGORIES.length]
    const price = 10 + ((n * 7) % 30) + 0.9
    return {
      id: `mock-${n}`,
      handle: `sample-product-${n}`,
      vendor: BRANDS[n % BRANDS.length],
      title: `Sample ${category} ${n}`,
      category,
      image: placeholder(`Product ${n}`, COLORS[n % COLORS.length], 645, 775),
      aspectRatio: 0.8326,
      price,
      compareAtPrice: Math.round(price * 1.3 * 100) / 100,
      memberPrice: Math.round(price * 0.9 * 100) / 100,
      memberLabel: 'Member Price',
      unit: '50ml',
      rating: 4 + (n % 10) / 10,
      reviewCount: (n * 13) % 400,
    }
  })
