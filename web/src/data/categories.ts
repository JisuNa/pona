// Category menus (hamburger drawer and desktop nav) from GET /categories. Server-only: layouts fetch them and pass them down.
import { fetchCategoryTree } from './api'
import { categoryHref, type CategoryItem } from './catalog'
import { categories, type Category } from './navigation'

const toCategory = (root: CategoryItem): Category => ({
  handle: `category-${root.id}`,
  title: root.name,
  href: categoryHref(root.id),
  groups: [{ items: root.children.map((c) => ({ title: c.name, href: categoryHref(c.id) })) }],
})

// An unreachable API falls back to the static navigation.ts categories instead of failing the page.
export async function fetchMenuCategories(): Promise<Category[]> {
  try {
    return (await fetchCategoryTree()).map(toCategory)
  } catch (e) {
    console.error('GET /categories failed', e)
    return categories
  }
}
