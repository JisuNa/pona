import { notFound } from 'next/navigation'
import Product from '@/views/Product'
import ProductDetail from '@/views/ProductDetail'
import { fetchProduct } from '@/data/api'
import { parseId } from '@/data/catalog'
import { getProduct } from '@/data/products'

// Numeric handles are API product ids; the others are the mock pages that home, search and collections link to.
const isApiProduct = (handle: string) => /^\d+$/.test(handle)

async function loadProduct(handle: string) {
  const id = parseId(handle)
  return (id !== null && (await fetchProduct(id))) || notFound()
}

// Mock title format: "Vendor | Product title – PONA", vendor capitalised.
export async function generateMetadata({ params }: PageProps<'/products/[handle]'>) {
  const { handle } = await params
  if (isApiProduct(handle)) return { title: `${(await loadProduct(handle)).name} – PONA` }
  const { vendor, title } = getProduct(handle)
  return { title: `${vendor[0].toUpperCase()}${vendor.slice(1)} | ${title} – PONA` }
}

export default async function Page({ params }: PageProps<'/products/[handle]'>) {
  const { handle } = await params
  if (isApiProduct(handle)) return <ProductDetail product={await loadProduct(handle)} />
  return <Product handle={handle} />
}
