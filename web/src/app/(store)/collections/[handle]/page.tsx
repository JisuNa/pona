import Collection from '@/views/Collection'
import { getCollection } from '@/data/collections'

// Unknown handles render the holiday collection (getCollection), so they take its title.
const titles: Record<string, string> = {
  '26-pona-holiday': 'Sample Sale – PONA',
  'members-deal': 'Member Deals – PONA',
  skin_care: 'Face Care – PONA',
  'brand-sample': 'Sample Brand – PONA',
}

export async function generateMetadata({ params }: PageProps<'/collections/[handle]'>) {
  return { title: titles[getCollection((await params).handle).handle] }
}

export default async function Page({ params }: PageProps<'/collections/[handle]'>) {
  const { handle } = await params
  return <Collection handle={handle} />
}
