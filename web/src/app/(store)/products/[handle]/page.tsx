import Product from '@/views/Product'
import { getProduct } from '@/data/products'

// Title format: "Vendor | Product title – PIYONNA", vendor capitalised.
export async function generateMetadata({ params }: PageProps<'/products/[handle]'>) {
  const { vendor, title } = getProduct((await params).handle)
  return { title: `${vendor[0].toUpperCase()}${vendor.slice(1)} | ${title} – PIYONNA` }
}

export default async function Page({ params }: PageProps<'/products/[handle]'>) {
  const { handle } = await params
  return <Product handle={handle} />
}
