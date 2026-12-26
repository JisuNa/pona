'use client'

import { useState } from 'react'
import type { Product } from '../../data/types'
import type { FacetGroup } from '../../data/collections'
import { Icon } from './icons'

export type Selected = Record<string, string[]>
export type Price = { min: string; max: string }

// Brand facet values drop punctuation and spell & as N (e.g. "A&B Lab" → abnblab).
const norm = (s: string) => s.toLowerCase().replace(/&/g, 'n').replace(/[^a-z0-9]/g, '')
// Which facet values a product carries. Live facets come from the store's search API; the mock matches them against card fields.
// ponytail: cards carry no skin-concern data, so Needs values match every product; add per-product needs when the API exists.
const matches: Record<FacetGroup['key'], (p: Product, v: string) => boolean> = {
  category: (p, v) => p.category === v,
  brand: (p, v) => norm(p.vendor) === norm(v),
  offer: (p, v) => p.badge === v,
  collection: (p, v) => !!p.tag && norm(v).startsWith(norm(p.tag.label)), // 'Best Sellers' facet <-> 'Bestseller' tag
  needs: () => true,
}

// Search results have no live facet data: derive the groups and counts from the products.
export function buildFacets(products: Product[]): FacetGroup[] {
  const group = (key: FacetGroup['key'], label: string, values: (p: Product) => (string | undefined)[]): FacetGroup => {
    // Keyed like `matches` compares, so spelling variants ("A-B" / "AB") make one option.
    const counts = new Map<string, [string, number]>()
    for (const p of products)
      for (const v of values(p)) {
        if (!v) continue
        const k = key === 'brand' ? norm(v) : v
        counts.set(k, [counts.get(k)?.[0] ?? v, (counts.get(k)?.[1] ?? 0) + 1])
      }
    return { key, label, options: [...counts.values()] }
  }
  return [
    group('category', 'Categories', (p) => [p.category]),
    group('brand', 'Brands', (p) => [p.vendor]),
    group('offer', 'Offers', (p) => [p.badge]),
    group('collection', 'Collections', (p) => [p.tag?.label]),
  ].filter((g) => g.options.length)
}

// Empty or unparsable input is NaN, which no price compares against: the bound is ignored.
const bound = (s: string) => parseFloat(s.replace(',', '.'))

export const applyFacets = (products: Product[], sel: Selected, price: Price) =>
  products.filter(
    (p) =>
      Object.entries(sel).every(([key, vs]) => !vs.length || vs.some((v) => matches[key as FacetGroup['key']](p, v))) &&
      !(p.price < bound(price.min)) &&
      !(p.price > bound(price.max)),
  )

const Check = ({ checked }: { checked: boolean }) =>
  checked ? (
    <svg className="block shrink-0 text-semantic-component-control-active-fill" width="20" height="20" viewBox="0 0 20 20" fill="none" aria-hidden="true">
      <path fillRule="evenodd" clipRule="evenodd" d="M4 0C1.79086 0 0 1.79086 0 4V16C0 18.2091 1.79086 20 4 20H16C18.2091 20 20 18.2091 20 16V4C20 1.79086 18.2091 0 16 0H4ZM8.79198 14.0511L15.4801 6.02533L14.5198 5.2251L8.70799 12.1993L5.44193 8.93327L4.55804 9.81715L8.79198 14.0511Z" fill="currentColor" />
    </svg>
  ) : (
    <svg className="block shrink-0 text-semantic-icon-teritary" width="20" height="20" viewBox="0 0 20 20" fill="none" aria-hidden="true">
      <path d="M16 19V20H4V19H16ZM19 16V4C19 2.34315 17.6569 1 16 1H4C2.34315 1 1 2.34315 1 4V16C1 17.6569 2.34315 19 4 19V20L3.79395 19.9951C1.68056 19.8879 0 18.14 0 16V4C0 1.79086 1.79086 0 4 0H16C18.2091 0 20 1.79086 20 4V16C20 18.2091 18.2091 20 16 20V19C17.6569 19 19 17.6569 19 16Z" fill="currentColor" />
    </svg>
  )

// Live's show-more on Categories: the first 10 options until expanded.
// ponytail: live's exact threshold is unknown; seen: 11 options all shown (26-piyonna-holiday), 61 cut to 10 (/search).
const SHOW_MORE_AT = 10
const showMore = (f: FacetGroup) => f.key === 'category' && f.options.length > 11

type Props = { facets: FacetGroup[]; selected: Selected; onToggle: (key: string, value: string) => void; price: Price; onPrice: (p: Price) => void; priceMax: string; idPrefix: string; drawer?: boolean }

// Facet accordions as rendered live: Categories, Needs, Brands, Offers, Collections, then the Price range inputs.
// Desktop sidebar panels sit flush; drawer panels are inset by 16px.
export function FacetList({ facets, selected, onToggle, price, onPrice, priceMax, idPrefix, drawer }: Props) {
  const [more, setMore] = useState(false)
  const panel = `group relative after:absolute after:bottom-0 after:h-px after:bg-semantic-divider-thin ${drawer ? 'px-4 after:left-4 after:w-[calc(100%-32px)]' : 'after:left-0 after:w-full'}`
  const summary = (label: string) => (
    <summary className="flex cursor-pointer list-none items-center justify-between min-h-14 py-4 [&::-webkit-details-marker]:hidden">
      <span className={`typo-16-bold text-semantic-text-primary whitespace-nowrap cursor-pointer ${drawer ? '' : 'mr-[4.8px]'}`}>{label}</span>
      <span className="mr-1 h-5 w-5">
        <Icon name="caret" size={20} className="transition-transform group-open:rotate-[180deg]" />
      </span>
    </summary>
  )
  return (
    <div className={drawer ? '' : 'flex-1 min-h-0 overflow-y-auto overflow-x-hidden mr-[12.8px] [scrollbar-width:none]'}>
      {facets.map((f) => (
        <details className={panel} key={f.key} open>
          {summary(f.label)}
          <div className="flex w-full flex-col gap-4 pb-4">
            <ul className={`m-0 flex list-none flex-col p-0 ${f.key === 'brand' ? 'relative max-h-[280px] overflow-y-auto' : ''}`} aria-label={f.label}>
              {(showMore(f) && !more ? f.options.slice(0, SHOW_MORE_AT) : f.options).map(([value, count], i) => {
                const id = `${idPrefix}-${f.key}-${i}`
                const checked = selected[f.key]?.includes(value) ?? false
                return (
                  <li className="flex h-12 min-w-0 shrink-0 items-center border-t border-solid border-semantic-divider-thin first:border-t-0" key={value}>
                    <div className="relative flex w-full items-center">
                      <input type="checkbox" id={id} className="peer absolute top-1/2 left-0 m-0 h-4 w-4 -translate-y-1/2 appearance-none opacity-0" checked={checked} onChange={() => onToggle(f.key, value)} />
                      <label htmlFor={id} className="relative flex w-full cursor-pointer pr-4 leading-4 peer-focus-visible:outline-2 peer-focus-visible:-outline-offset-2 peer-focus-visible:outline-black">
                        <Check checked={checked} />
                        <span className="typo-14-regular text-semantic-text-primary overflow-hidden text-ellipsis whitespace-nowrap pl-2 select-none">{value}</span>
                        <span className="typo-14-regular text-semantic-text-quaternary ml-[6px] select-none">{count}</span>
                      </label>
                    </div>
                  </li>
                )
              })}
            </ul>
            {showMore(f) && (
              <button type="button" className="my-1 flex cursor-pointer items-center gap-[6px] text-[14px] leading-[22.4px] text-[rgba(0,0,0,0.81)]" aria-expanded={more} onClick={() => setMore(!more)}>
                <span className="flex size-4 items-center justify-center" aria-hidden="true">
                  <svg viewBox="0 0 20 20" width="14" height="14" fill="currentColor">
                    <path d="M9.53125 10.4688V16.25H10.4687V10.4688H16.25V9.53125H10.4688V3.75H9.53125V9.53125H3.75V10.4688H9.53125Z" />
                  </svg>
                </span>
                <span>{more ? 'Show less' : 'Show more'}</span>
              </button>
            )}
          </div>
        </details>
      ))}
      <details className={panel} open>
        {summary('Price')}
        <div className="flex w-full flex-col gap-4 pb-4">
          <div className="flex items-center px-2">
            {(['min', 'max'] as const).map((k, i) => (
              <div key={k} className="contents">
                {i === 1 && <div className="typo-16-bold text-semantic-text-primary flex flex-none items-center justify-center px-2">-</div>}
                <div className="relative flex min-w-0 flex-1">
                  <input
                    type="text"
                    inputMode="decimal"
                    aria-label={k === 'min' ? 'From' : 'To'}
                    className="typo-16-regular text-semantic-text-primary h-11 w-full min-w-0 flex-auto border border-solid border-black bg-transparent px-4 text-right outline-none"
                    placeholder={k === 'min' ? '0' : priceMax}
                    value={price[k]}
                    onChange={(e) => onPrice({ ...price, [k]: e.target.value.replace(/[^\d.,]/g, '') })}
                  />
                </div>
              </div>
            ))}
            <span className="typo-16-bold text-semantic-text-strong ml-2 flex flex-none items-center">€</span>
          </div>
          <div className={drawer ? 'h-[60px]' : 'h-11'}></div>
        </div>
      </details>
    </div>
  )
}

export function FacetActions({ count, onClear, onResults, desktop }: { count: number; onClear: () => void; onResults: () => void; desktop?: boolean }) {
  return (
    <div
      className={
        desktop
          ? 'sticky bottom-0 z-[8] mt-auto flex h-[66px] flex-none items-stretch justify-center gap-[10px] bg-white py-2 pr-4 before:absolute before:top-0 before:-left-4 before:h-px before:w-[calc(100%+16px)] before:bg-semantic-divider-thin after:absolute after:bottom-0 after:-left-4 after:h-px after:w-[calc(100%+16px)] after:bg-semantic-divider-thin'
          : 'sticky bottom-0 z-[8] mt-auto flex h-[66px] flex-none items-stretch gap-[10px] border-t border-solid border-[rgba(0,0,0,0.06)] bg-white px-4 py-2'
      }
    >
      <button type="button" className="flex h-[50px] w-[50px] min-w-[50px] flex-none cursor-pointer items-center justify-center border border-solid border-semantic-border-secondary bg-white hover:bg-[#f5f5f5]" aria-label="Clear all" onClick={onClear}>
        <Icon name="refresh" size={24} color="var(--color-semantic-icon-strong)" />
      </button>
      <button className="typo-16-bold text-semantic-text-strong-inverse block flex-grow cursor-pointer bg-semantic-fill-strong px-6 py-[12.8px] text-center hover:bg-[rgba(18,18,18,0.85)]" type="button" onClick={onResults}>
        Results<span className="text-semantic-text-quaternary typo-16-semibold ml-1">({count})</span>
      </button>
    </div>
  )
}
