import type { Metadata } from 'next'
import { getSession } from '@/data/session'
import Account from '@/views/Account'

export const metadata: Metadata = { title: 'Orders - PONA - Account' }

export default async function Page() {
  return <Account tab="orders" session={await getSession()} />
}
