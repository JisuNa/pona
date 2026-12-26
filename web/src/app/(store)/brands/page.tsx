import type { Metadata } from 'next'
import Link from 'next/link'
import { connection } from 'next/server'
import { fetchBrands } from '@/data/api'
import { brandHref } from '@/data/catalog'

export const metadata: Metadata = { title: 'Brands – PONA' }

export default async function Page() {
  await connection() // not prerendered: the build must not depend on the API
  const brands = await fetchBrands()
  return (
    <div className="pt-[23px] pb-[72px]">
      <h1 className="m-0 typo-18-bold text-semantic-text-primary">Brands</h1>
      {brands.length === 0 && <p className="typo-16-regular py-20 text-center text-semantic-text-tertiary">No brands found.</p>}
      <ul className="m-0 mt-[12px] grid list-none gap-x-[32px] p-0 md:grid-cols-3 min-[1025px]:grid-cols-4">
        {brands.map((b) => (
          <li key={b.id} className="border-b border-solid border-semantic-divider-thin">
            <Link href={brandHref(b.id)} className="flex min-h-[56px] items-center py-[12px] typo-16-semibold text-semantic-text-strong no-underline hover:underline">
              {b.name}
            </Link>
          </li>
        ))}
      </ul>
    </div>
  )
}
