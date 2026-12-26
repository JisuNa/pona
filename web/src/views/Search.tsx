'use client'

import { useEffect, useState } from 'react'
import Link from 'next/link'
import { CollectionView } from './Collection'
import { SearchHeader } from '../components/collection/BrandHeader'
import { euro } from '../data/format'
import { pool, search } from '../data/search'

// Live search sort list (no Relevance; price labels differ from the collection template's).
const sorts: [string, string][] = [
  ['most-reviewed', 'Most reviewed'],
  ['best-selling', 'Bestsellers'],
  ['created-descending', 'Newest'],
  ['price-ascending', 'Price: Low to High'],
  ['price-descending', 'Price: High to Low'],
]

export default function Search({ q, categories }: { q: string; categories: string[] }) {
  const term = q.trim()
  const { products, count, facets } = search(q)
  return (
    <>
      <SearchHeader q={q} />
      {products.length > 0 ? (
        <CollectionView
          key={q}
          categories={categories}
          handle={term ? 'search' : 'all'} // 'search' pads the desktop toolbar by 16px, which live does only with a query
          data={{
            handle: 'search',
            count,
            sorts,
            spacer: { mobile: 20, desktop: 40 },
            facets,
            products,
          }}
        />
      ) : (
        <NoResults q={term} />
      )}
    </>
  )
}

// main-search section, zero-results branch: message + 6 random "Recommended Products" (search-recommend-random).
function NoResults({ q }: { q: string }) {
  // Shuffled after hydration so the server HTML and the first client render match.
  const [picks, setPicks] = useState(() => pool.slice(0, 6))
  useEffect(() => setPicks([...pool].sort(() => Math.random() - 0.5).slice(0, 6)), [])
  return (
    <>
      <div className="flex w-full flex-col gap-[60px]">
        <div className="w-full py-[40px]">
          <h4 className="typo-16-semibold mb-[10px] text-center text-semantic-text-primary">No Results</h4>
          <p className="typo-16-regular text-center text-semantic-text-tertiary">
            Sorry, no results for <b className="font-bold">"{q}"</b>. Try searching something else.
          </p>
        </div>
        <div className="w-full pt-[4px]">
          <p className="typo-14-semibold flex h-[44px] items-center text-semantic-text-primary">Recommended Products</p>
          <div className="flex flex-col gap-x-[16px] gap-y-[20px] md:grid md:grid-cols-2">
            {picks.map((p) => (
              <Link key={p.id} href={`/products/${p.handle}`} className="flex items-start gap-[16px] text-semantic-text-strong no-underline">
                <div className="relative size-[108px] shrink-0 overflow-hidden rounded-[8px] bg-[rgba(0,0,0,0.02)]">
                  <img src={p.image} alt={p.title} width="300" height="300" loading="lazy" className="block size-full object-cover" />
                </div>
                <div className="flex flex-col gap-[6px] overflow-hidden">
                  <div className="flex flex-col gap-[2px]">
                    <span className="typo-14-semibold flex h-[21px] items-center text-semantic-text-primary">{p.vendor}</span>
                    <span className="typo-14-regular block truncate text-semantic-text-primary">{p.title}</span>
                  </div>
                  <div className="flex flex-col">
                    <div className="flex flex-wrap items-baseline gap-x-[6px]">
                      <span className="typo-18-bold text-semantic-text-strong">{euro(p.price)}</span>
                      {p.compareAtPrice && <span className="typo-12-regular text-semantic-text-tertiary line-through">{euro(p.compareAtPrice)}</span>}
                    </div>
                    {p.memberPrice !== undefined && (
                      <div className="flex flex-wrap items-baseline gap-x-[6px] text-semantic-accent-coral-primary">
                        <span className="typo-18-bold">{euro(p.memberPrice)}</span>
                        <span className="typo-12-medium">Member Price</span>
                      </div>
                    )}
                  </div>
                </div>
              </Link>
            ))}
          </div>
        </div>
      </div>
      <div className="h-[20px] min-[750px]:h-[40px]"></div>
    </>
  )
}
