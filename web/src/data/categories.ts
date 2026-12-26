// Hamburger drawer categories from the product service (GET /categories via the gateway). Server-only: layouts fetch them and pass them down.
import { categories, type Category } from './navigation'

type CategoryItem = { id: number; name: string; sortOrder: number; children: CategoryItem[] }

const API_URL = process.env.API_URL ?? 'http://localhost:8000'

// The API has names only, so links reuse the collection hrefs in navigation.ts, matched by name.
// A sub-category missing there links to its parent; a top-level one missing there links to the search catalogue.
const toCategory = (root: CategoryItem): Category => {
  const nav = categories.find((c) => c.title === root.name)
  const href = nav?.href ?? '/search'
  const links = nav?.groups.flatMap((g) => g.items) ?? []
  return {
    handle: nav?.handle ?? `category-${root.id}`,
    title: root.name,
    href,
    groups: [{ label: nav?.groups[0]?.label, items: root.children.map((c) => ({ title: c.name, href: links.find((l) => l.title === c.name)?.href ?? href })) }],
  }
}

// An unreachable API falls back to the static navigation.ts categories instead of failing the page.
export async function fetchDrawerCategories(): Promise<Category[]> {
  try {
    // revalidate: '/' and the 404 page are prerendered, so an uncached fetch would freeze the build-time list (or the fallback).
    const res = await fetch(`${API_URL}/categories`, { next: { revalidate: 60 }, signal: AbortSignal.timeout(3000) })
    if (!res.ok) {
      console.error(`GET /categories failed: ${res.status}`)
      return categories
    }
    const body: { data: { items: CategoryItem[] } } = await res.json()
    return body.data.items.map(toCategory)
  } catch (e) {
    console.error('GET /categories failed', e)
    return categories
  }
}
