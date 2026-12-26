import { notFound } from 'next/navigation'
import CategoryHeader from '@/components/collection/CategoryHeader'
import ProductList from '@/components/collection/ProductList'
import { fetchCategoryProducts, fetchCategoryTree } from '@/data/api'
import { categoryHref, parseId, toProductSort, type CategoryItem } from '@/data/catalog'

// From the top-level category down to the one with this id; empty when there is none.
function pathTo(id: number | null, items: CategoryItem[]): CategoryItem[] {
  for (const item of items) {
    if (item.id === id) return [item]
    const rest = pathTo(id, item.children)
    if (rest.length) return [item, ...rest]
  }
  return []
}

export async function generateMetadata({ params }: PageProps<'/categories/[id]'>) {
  const category = pathTo(parseId((await params).id), await fetchCategoryTree()).at(-1)
  return category ? { title: `${category.name} – PONA` } : {}
}

export default async function Page({ params, searchParams }: PageProps<'/categories/[id]'>) {
  const id = parseId((await params).id)
  if (id === null) notFound()
  const sort = toProductSort((await searchParams).sort)
  const [tree, products] = await Promise.all([fetchCategoryTree(), fetchCategoryProducts(id, sort, 0)])
  const path = pathTo(id, tree)
  const category = path.at(-1)
  if (!products || !category) notFound()

  // Tabs: the sub-categories, or the siblings of a category without any.
  const section = category.children.length ? category : (path.at(-2) ?? category)
  const link = (c: CategoryItem): [string, string] => [c.name, categoryHref(c.id)]
  return (
    <>
      <CategoryHeader
        title={section.name}
        menu={tree.map(link)}
        tabs={[['All', categoryHref(section.id)], ...section.children.map(link)]}
        active={category === section ? 'All' : category.name}
      />
      <ProductList key={`${id}-${sort}`} path={categoryHref(id)} sort={sort} first={products} />
    </>
  )
}
