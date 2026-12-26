import type { ReactNode } from 'react'
import Layout from '@/components/Layout'

export default function StoreLayout({ children }: { children: ReactNode }) {
  return <Layout>{children}</Layout>
}
