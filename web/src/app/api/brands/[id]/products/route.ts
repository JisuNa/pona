import { fetchBrandProducts } from '@/data/api'
import { productPageResponse } from '@/data/productPage'

export async function GET(request: Request, { params }: RouteContext<'/api/brands/[id]/products'>) {
  return productPageResponse(request, (await params).id, fetchBrandProducts)
}
