import type { ReactNode } from 'react'
import Layout from '@/components/Layout'
import { fetchMenuCategories } from '@/data/categories'

export default async function StoreLayout({ children }: { children: ReactNode }) {
  return <Layout categories={await fetchMenuCategories()}>{children}</Layout>
}
