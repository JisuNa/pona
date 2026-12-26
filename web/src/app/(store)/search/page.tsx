import type { Metadata } from 'next'
import Search from '@/views/Search'
import { search } from '@/data/search'

export async function generateMetadata({ searchParams }: PageProps<'/search'>): Promise<Metadata> {
  const { q } = await searchParams
  if (typeof q !== 'string' || !q.trim()) return { title: 'Search – PONA' }
  return { title: `Search: ${search(q).titleCount} results found for "${q.trim()}" – PONA` }
}

export default async function Page({ searchParams }: PageProps<'/search'>) {
  const { q } = await searchParams
  return <Search q={typeof q === 'string' ? q : ''} />
}
