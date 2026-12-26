// Mock collection pages (26-piyonna-holiday, members-deal, skin_care, brand-sample) until the API exists.
import { mockProducts, placeholder } from './mock'
import type { Product } from './types'

export type LandingSection =
  | { type: 'promotion'; pc: string; mo: string; title: string[]; subtitle: string } // one string per title line
  | { type: 'summary'; tag: string; title: string; text: string }
  | { type: 'image'; pc: string; mo: string }
  | { type: 'carousel'; products: Product[] }
export type FacetGroup = { key: 'category' | 'brand'; label: string; options: [string, number?][] } // count omitted -> none shown
export type CollectionData = {
  handle: string
  count: number // total products reported by the store; the mock list holds only the first page
  sorts: [string, string][]
  spacer: { mobile: number; desktop: number }
  guestCta?: boolean
  brand?: { name: string; description: string; banner: string }
  tabs?: { title: string; menu: [string, string][]; tabs: string[] } // title dropdown + category chips
  landing?: LandingSection[]
  facets?: FacetGroup[] // facet groups and counts; omitted -> derived from the products (search)
  products: Product[]
}

// The category tabs match on the alt text: "piyonna {title} Face Care {tab} ...".
const tabOf: Record<string, string> = { 'Liquid Toner': 'Toner Liquid Toner', 'Cleansing Foam': 'Cleanser Cleansing Foam' }
const tag = (label: string) => ({ label, color: '#9E4C88', background: '#F9EBF3' })

// Mock cards with varied card states: badge, tags, both member labels, with and without a compare-at price or unit.
export const cards = (count: number, start: number): Product[] =>
  mockProducts(count, start).map((p, i) => ({
    ...p,
    alt: `piyonna ${p.title} Face Care ${tabOf[p.category] ?? p.category}`,
    memberLabel: i % 2 ? 'Member Price' : 'Member Deal',
    compareAtPrice: i % 5 === 4 ? undefined : p.compareAtPrice,
    unit: i % 7 === 3 ? undefined : p.unit,
    badge: i % 7 === 1 ? 'Flash Sale' : undefined,
    tag: [tag('Trending'), tag('Bestseller')][i % 4],
  }))

const sorts: [string, string][] = [
  ['most-reviewed', 'Most reviewed'],
  ['best-selling', 'Bestsellers'],
  ['created-descending', 'Newest'],
  ['price-ascending', 'Price: Low to High'],
  ['price-descending', 'Price: High to Low'],
]
const withRecommended: [string, string][] = [['manual', 'Recommended'], ...sorts]

// More than 5 brands: the list scrolls.
const facets: FacetGroup[] = [
  { key: 'brand', label: 'Brands', options: [['Brand A', 24], ['Brand B', 24], ['Brand C', 23], ['Brand D', 23], ['Brand E', 6], ['Brand F', 5], ['Brand G', 4], ['Brand H', 3]] },
]
// Category options come from GET /categories (CollectionView fills them in); the mock keeps only the group.
export const withCategories: FacetGroup[] = [{ key: 'category', label: 'Categories', options: [] }, ...facets]

const holidayProducts = cards(24, 101)
const holiday: CollectionData = {
  handle: '26-piyonna-holiday',
  count: 120,
  sorts: withRecommended,
  spacer: { mobile: 84, desktop: 106 },
  landing: [
    { type: 'promotion', pc: placeholder('Promotion', '#c97b93', 1920, 440), mo: placeholder('Promotion', '#c97b93', 780, 880), title: ['Sample Sale'], subtitle: 'Sample promotion subtitle' },
    { type: 'carousel', products: holidayProducts },
  ],
  facets: withCategories,
  products: holidayProducts,
}

const collections: Record<string, CollectionData> = {
  '26-piyonna-holiday': holiday,
  'members-deal': {
    handle: 'members-deal',
    count: 120,
    sorts,
    spacer: { mobile: 84, desktop: 106 },
    guestCta: true,
    landing: [
      { type: 'promotion', pc: placeholder('Promotion', '#7b93c9', 1920, 440), mo: placeholder('Promotion', '#7b93c9', 780, 880), title: ['Sample', 'Member Deals'], subtitle: 'Sample promotion subtitle' },
      { type: 'summary', tag: 'Members', title: 'Sample summary title', text: 'A short sample sentence about the member deals.' },
      { type: 'image', pc: placeholder('Image', '#a47bc9', 1920, 600), mo: placeholder('Image', '#a47bc9', 780, 780) },
    ],
    facets: withCategories,
    products: cards(24, 131),
  },
  skin_care: {
    handle: 'skin_care',
    count: 240,
    sorts,
    spacer: { mobile: 72, desktop: 50 },
    tabs: {
      title: 'Face Care',
      menu: [['Face Care', '/collections/skin_care'], ['Face Mask', '/collections/mask_pack'], ['Sun Care', '/collections/sun_care'], ['Makeup', '/collections/makeup'], ['Hair & Body Care', '/collections/hair_body_care']],
      tabs: ['All', 'Cleanser', 'Toner', 'Serum', 'Cream', 'Lotion', 'Face Oil', 'Eye Care', 'Skincare Set', 'Beauty Devices'],
    },
    facets,
    products: cards(36, 161).filter((p) => p.category !== 'Sheet Mask' && p.category !== 'Sun Lotion'), // 24 left
  },
  'brand-sample': {
    handle: 'brand-sample',
    count: 3,
    sorts: withRecommended,
    spacer: { mobile: 84, desktop: 106 },
    brand: {
      name: 'Sample Brand',
      // Long enough to be cut behind "Show more" on desktop too.
      description:
        'Sample Brand is a made-up skincare brand used to fill this page. This text stands in for the brand story and is long enough to run over two lines on a wide screen, so the header has something to shorten. A real description would say where the brand comes from, which ingredients it works with and who its products are for. It might also mention the best-known product lines, how they are meant to be combined in a daily routine and what makes the textures different. Until the API provides that text, these sentences keep the layout honest and the button below them useful.',
      banner: placeholder('Brand banner', '#7bc9a4', 1025, 547),
    },
    facets: [
      { key: 'category', label: 'Categories', options: [] },
      { key: 'brand', label: 'Brands', options: [['Sample Brand', 3]] },
    ],
    products: cards(3, 204).map((p) => ({ ...p, vendor: 'Sample Brand' })), // 204 = Serum, Cream, Liquid Toner
  },
}

// Every product above, for the search index.
export const collectionProducts = Object.values(collections).flatMap((c) => c.products)

// Unknown handle: the current campaign collection.
export const getCollection = (handle: string) => (Object.hasOwn(collections, handle) ? collections[handle] : holiday)
