import Collection from '@/views/Collection'
import { getCollection } from '@/data/collections'
import { fetchCategoryNames } from '@/data/categories'

// Unknown handles render the holiday collection (getCollection), so they take its title.
const titles: Record<string, string> = {
  '26-piyonna-holiday': 'Sample Sale – PIYONNA',
  'members-deal': 'Member Deals – PIYONNA',
  skin_care: 'Face Care – PIYONNA',
  'brand-sample': 'Sample Brand – PIYONNA',
}

export async function generateMetadata({ params }: PageProps<'/collections/[handle]'>) {
  return { title: titles[getCollection((await params).handle).handle] }
}

export default async function Page({ params }: PageProps<'/collections/[handle]'>) {
  const { handle } = await params
  return <Collection handle={handle} categories={await fetchCategoryNames()} />
}
