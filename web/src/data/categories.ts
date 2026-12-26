// Category tree from the product service (GET /categories via the gateway). Server-only: pages fetch it and pass the names down.
type CategoryItem = { id: number; name: string; sortOrder: number; children: CategoryItem[] }

const API_URL = process.env.API_URL ?? 'http://localhost:8000'

// Leaf category names in the API's order (sortOrder, then id). The filter sidebar lists the leaves, not the top-level groups.
const leaves = (items: CategoryItem[]): string[] => items.flatMap((c) => (c.children.length ? leaves(c.children) : [c.name]))

// An unreachable API leaves the Categories group out instead of failing the page.
export async function fetchCategoryNames(): Promise<string[]> {
  try {
    const res = await fetch(`${API_URL}/categories`)
    if (!res.ok) {
      console.error(`GET /categories failed: ${res.status}`)
      return []
    }
    const body: { data: { items: CategoryItem[] } } = await res.json()
    return leaves(body.data.items)
  } catch (e) {
    console.error('GET /categories failed', e)
    return []
  }
}
