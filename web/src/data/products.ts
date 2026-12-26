// Mock product pages until the product API is wired in. The first entry is the fallback for unknown handles.
import { mockProducts, placeholder } from './mock'
import type { Product } from './types'

export type ReviewNeed = 'Anti-Blemish' | 'Anti-Aging' | 'Hydration' | 'Anti-Dark Spots' | 'Anti-Redness'
// `original`: Korean text of a translated review.
export type PdpReview = { rating: number; username: string; date: string; content: string; images: string[]; country: string; shade?: string; needs?: ReviewNeed[]; original?: string }
type Carousel = { title: string; seeMoreHref?: string; products: Product[] }
export type PdpProduct = {
  handle: string
  vendor: string
  vendorUrl: string
  title: string
  imageAlt: string
  images: { src: string; width: number; height: number }[]
  tag?: { href: string; label: string; color: string; background: string }
  discount: string
  compareAtPrice: string
  price: string
  unitSize: string
  unitPrice: string
  unitPer: string
  memberPrice?: string
  memberDeal?: { startsAt: number; endsAt: number } // unix seconds; countdown bar under the gallery
  fedexOffer: boolean // dispatch countdown + FedEx sign-up box
  descriptionHtml: string
  usageHtml: string
  ingredientsHtml: string
  aiSummary?: { satisfaction: string; points: string[]; highlight: string }
  coupon: { code: string; steps: { discount: string; minimum: string }[]; caption?: string } // mobile only
  banner?: { desktop: string; mobile: string; href: string }
  reviews: { rating: number; count: number; items: PdpReview[] } | null
  carousels: Carousel[]
}

// The gallery appends `?width=N` to each src; the trailing `#` keeps that out of the SVG.
const gallery = (count: number, color: string) =>
  Array.from({ length: count }, (_, i) => ({ src: `${placeholder(`Image ${i + 1}`, color, 1200, 1440)}#`, width: 1200, height: 1440 }))

const photo = (n: number) => placeholder(`Photo ${n}`, n % 2 ? '#c9a47b' : '#7b93c9', 600, 600)

// Runs on the server only; the components get the result as props, so hydration is not affected.
// Weekly deal ending Monday 00:00 UTC: the bar shows days, then HH:MM:SS on the last day.
// ponytail: computed once per server start, so the bar disappears after that Monday until a restart; the API will send real dates.
const DAY = 86400
const now = Math.floor(Date.now() / 1000)
const dealEnd = now - ((now - 4 * DAY) % (7 * DAY)) + 7 * DAY // 1970-01-05 was a Monday

const tag = { label: 'Sample Tag', color: '#9E4C88', background: '#F9EBF3' }

const brandCarousel: Carousel = { title: 'More from this brand', products: mockProducts(8, 801).map((p) => ({ ...p, vendor: 'Sample Brand' })) }
// Every third card has no member price, so the discount row shows too.
const flashSaleCarousel: Carousel = {
  title: 'Flash Sale',
  seeMoreHref: '/collections/unbeatable-prices',
  products: mockProducts(12, 811).map((p, i) => ({ ...p, badge: 'Flash Sale', tag, memberLabel: 'Member Deal', memberPrice: i % 3 === 2 ? undefined : p.memberPrice })),
}
const categoryCarousel: Carousel = { title: 'More in this category', seeMoreHref: '/search?q=Serum', products: mockProducts(12, 831) }

const descriptionHtml =
  '<h3>A sample product for everyday care</h3><p>This is placeholder copy for the product description. It shows how a heading, a paragraph and a list are styled in the drawer.</p><ul><li>First sample benefit</li><li>Second sample benefit</li><li>Third sample benefit</li></ul>'
const usageHtml = '<h3>How to use</h3><p>Placeholder instructions: apply a small amount to clean skin and let it absorb.</p><ul><li>Use in the morning and evening</li><li>Store in a cool, dry place</li></ul>'
const ingredientsHtml =
  '<p>Ingredient A, Ingredient B, Ingredient C, Ingredient D, Ingredient E</p><p class="typo-13-regular" style="color: #8A8A8A; margin-top: 16px;">Sample list. It does not describe a real product.</p>'

// Longer than 10 lines in the drawer, so it is cut with "See more".
const longReview = Array.from({ length: 12 }, (_, i) => `This is sentence ${i + 1} of a long sample review, written to show how the text is cut in the list.`).join(' ')

const reviews: PdpReview[] = [
  { rating: 5, username: 'User1******', date: '2026.11.20', content: 'Sample review with three photos.', images: [photo(1), photo(2), photo(3)], country: 'FR', needs: ['Hydration'] },
  { rating: 4, username: 'User2******', date: '2026.11.24', content: 'Sample review with two photos and a shade.', images: [photo(4), photo(5)], country: 'US', shade: 'Shade 01' },
  { rating: 5, username: 'User3******', date: '2026.11.18', content: longReview, images: [], country: 'FR', needs: ['Anti-Aging', 'Hydration'] },
  { rating: 5, username: 'User4******', date: '2026.12.02', content: 'Sample review translated from Korean.', images: [photo(6), photo(7)], country: 'KR', needs: ['Anti-Dark Spots', 'Anti-Blemish'], original: '한국어로 작성된 샘플 리뷰입니다.' },
  { rating: 3, username: 'User5******', date: '2026.10.30', content: 'Sample review with an average rating.', images: [], country: '', needs: ['Anti-Dark Spots'] },
  { rating: 4, username: 'User6******', date: '2026.10.21', content: 'Sample review with two more photos.', images: [photo(8), photo(9)], country: '' },
  { rating: 5, username: 'User7******', date: '2026.10.12', content: 'Sample review with a single photo.', images: [photo(10)], country: 'US', needs: ['Anti-Redness'] },
  { rating: 2, username: 'User8******', date: '2026.09.28', content: 'Sample review with a low rating.', images: [], country: 'FR' },
  { rating: 5, username: 'User9******', date: '2026.09.15', content: 'Short sample review.', images: [], country: 'KR', shade: 'Shade 02', needs: ['Anti-Blemish', 'Anti-Redness'] },
  { rating: 4, username: 'User10******', date: '2026.08.19', content: 'Sample review without any skin needs.', images: [], country: 'US' },
  { rating: 1, username: 'User11******', date: '2026.08.03', content: 'Sample review with the lowest rating.', images: [], country: '' },
  { rating: 5, username: 'User12******', date: '2026.07.14', content: 'Oldest sample review in the list.', images: [], country: 'FR', needs: ['Hydration'] },
]

export const products: Record<string, PdpProduct> = {
  // Member price, deal countdown, AI summary, photo reviews.
  'sample-product-1': {
    handle: 'sample-product-1',
    vendor: 'Sample Brand',
    vendorUrl: '/collections/brand-sample',
    title: 'Sample Cream 1',
    imageAlt: 'Sample Cream 1',
    images: gallery(3, '#7b93c9'),
    tag: { ...tag, href: '/search' },
    discount: '-23%',
    compareAtPrice: '€23.27',
    price: '€17.90',
    memberPrice: '€16.11',
    memberDeal: { startsAt: dealEnd - 7 * DAY, endsAt: dealEnd },
    unitSize: '50ml',
    unitPrice: '€32.22',
    unitPer: '100ml',
    fedexOffer: false,
    descriptionHtml,
    usageHtml,
    ingredientsHtml,
    aiSummary: {
      satisfaction: '95% of sample buyers are satisfied.',
      points: ['First sample point summarising what reviewers mention most often', 'Second sample point about texture and everyday use'],
      highlight: 'This is a sample highlight.',
    },
    coupon: { code: 'SAMPLE10', steps: [{ discount: '-10%', minimum: 'orders €60+' }], caption: 'Stacks with Member Price' },
    reviews: { rating: 4.0, count: reviews.length, items: reviews },
    carousels: [brandCarousel, flashSaleCarousel, categoryCarousel],
  },
  // Sale price only, dispatch countdown with sign-up box, coupon steps, banner, reviews without photos.
  'sample-product-2': {
    handle: 'sample-product-2',
    vendor: 'Brand C',
    vendorUrl: '/collections/brand-c',
    title: 'Sample Liquid Toner 2',
    imageAlt: 'Sample Liquid Toner 2',
    images: gallery(2, '#7bc9a4'),
    discount: '-23%',
    compareAtPrice: '€32.37',
    price: '€24.90',
    unitSize: '50ml',
    unitPrice: '€49.80',
    unitPer: '100ml',
    fedexOffer: true,
    descriptionHtml,
    usageHtml,
    ingredientsHtml,
    coupon: {
      code: 'SAMPLE25',
      steps: [
        { discount: '-10%', minimum: 'orders €25+' },
        { discount: '-15%', minimum: 'orders €50+' },
        { discount: '-25%', minimum: 'orders €75+' },
      ],
    },
    banner: { desktop: placeholder('Banner', '#c97b93', 1920, 440), mobile: placeholder('Banner', '#c97b93', 1290, 600), href: '/collections/members-deal' },
    reviews: { rating: 3.0, count: 4, items: reviews.slice(7, 11) },
    carousels: [flashSaleCarousel, categoryCarousel],
  },
}

export const getProduct = (handle?: string): PdpProduct => (handle && Object.hasOwn(products, handle) ? products[handle] : undefined) ?? Object.values(products)[0]
