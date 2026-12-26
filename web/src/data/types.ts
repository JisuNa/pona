export type Product = {
  id: string
  handle: string
  vendor: string
  title: string
  category: string
  image: string
  alt?: string // live img alt: "pona {title} {category path}"; falls back to title
  aspectRatio: number
  price: number
  memberPrice?: number // set → card renders the member-price block (collection style) instead of the -N% row
  memberLabel?: 'Member Price' | 'Member Deal'
  compareAtPrice?: number
  discountPercent?: number // as printed by the theme; its rounding isn't derivable from the prices
  unit?: string // e.g. "50ml (€43.20 / 100ml)"
  badge?: string // e.g. "Flash Sale"
  tag?: { label: string; color: string; background: string }
  rating?: number
  reviewCount?: number
  soldOut?: boolean
}

// What a card needs at least: products from the API have no category, rating, ... Without a currency the price is in euro (mock data).
export type CardProduct = Pick<Product, 'id' | 'handle' | 'vendor' | 'title' | 'image' | 'aspectRatio' | 'price'> & Partial<Product> & { currency?: 'KRW' }
