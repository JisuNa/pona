import type { Metadata } from 'next'
import { getSession } from '@/data/session'
import Account from '@/views/Account'

export const metadata: Metadata = { title: 'Profile - PIYONNA - Account' }

export default async function Page() {
  return <Account tab="profile" session={await getSession()} />
}
