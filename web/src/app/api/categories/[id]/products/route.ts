import { fetchCategoryProducts } from '@/data/api'
import { productPageResponse } from '@/data/productPage'

export async function GET(request: Request, { params }: RouteContext<'/api/categories/[id]/products'>) {
  return productPageResponse(request, (await params).id, fetchCategoryProducts)
}
