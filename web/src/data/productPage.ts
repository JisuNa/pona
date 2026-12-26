import { isProductSort, parseId, type ProductPage } from './catalog'

// Response of the product-page route handlers: further pages of ProductList's infinite scroll. Route handlers, not
// server actions: the browser runs actions one at a time and cannot abort them.
export async function productPageResponse(request: Request, rawId: string, fetchPage: (id: number, sort: string, page: number) => Promise<ProductPage | null>) {
  const id = parseId(rawId)
  const query = new URL(request.url).searchParams
  const sort = query.get('sort')
  const page = query.get('page') ?? ''
  if (id === null || !isProductSort(sort) || !/^\d{1,6}$/.test(page)) return Response.json({ error: 'Invalid request' }, { status: 400 })
  try {
    const products = await fetchPage(id, sort, Number(page))
    return products ? Response.json(products) : Response.json({ error: 'Not found' }, { status: 404 })
  } catch (e) {
    console.error(e)
    return Response.json({ error: 'Bad gateway' }, { status: 502 })
  }
}
