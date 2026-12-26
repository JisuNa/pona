import { notFound } from 'next/navigation'
import ProductList from '@/components/collection/ProductList'
import { fetchBrandProducts, fetchBrands } from '@/data/api'
import { brandHref, parseId, toProductSort } from '@/data/catalog'

const findBrand = async (id: number | null) => (await fetchBrands()).find((b) => b.id === id)

export async function generateMetadata({ params }: PageProps<'/brands/[id]'>) {
  const brand = await findBrand(parseId((await params).id))
  return brand ? { title: `${brand.name} – PONA` } : {}
}

export default async function Page({ params, searchParams }: PageProps<'/brands/[id]'>) {
  const id = parseId((await params).id)
  if (id === null) notFound()
  const sort = toProductSort((await searchParams).sort)
  const [brand, products] = await Promise.all([findBrand(id), fetchBrandProducts(id, sort, 0)])
  if (!brand || !products) notFound()
  return (
    <>
      <h1 className="m-0 pt-[23px] pb-[4px] typo-18-bold text-semantic-text-primary">{brand.name}</h1>
      <ProductList key={`${id}-${sort}`} path={brandHref(id)} sort={sort} first={products} />
    </>
  )
}
