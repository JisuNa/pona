import type { Metadata } from 'next'
import Search from '@/views/Search'
import { search } from '@/data/search'
import { fetchCategoryNames } from '@/data/categories'

export async function generateMetadata({ searchParams }: PageProps<'/search'>): Promise<Metadata> {
  const { q } = await searchParams
  if (typeof q !== 'string' || !q.trim()) return { title: 'Search – PIYONNA' }
  return { title: `Search: ${search(q).titleCount} results found for "${q.trim()}" – PIYONNA` }
}

export default async function Page({ searchParams }: PageProps<'/search'>) {
  const { q } = await searchParams
  return <Search q={typeof q === 'string' ? q : ''} categories={await fetchCategoryNames()} />
}
