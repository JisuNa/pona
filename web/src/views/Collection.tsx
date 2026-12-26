'use client'

import { useEffect, useMemo, useRef, useState } from 'react'
import Link from 'next/link'
import ProductCard from '../components/ProductCard'
import Landing from '../components/collection/Landing'
import BrandHeader from '../components/collection/BrandHeader'
import CategoryHeader from '../components/collection/CategoryHeader'
import SortingFilter from '../components/collection/SortingFilter'
import { FacetActions, FacetList, applyFacets, buildFacets, type Selected } from '../components/collection/Facets'
import { Icon } from '../components/collection/icons'
import { getCollection, type CollectionData } from '../data/collections'
import type { Product } from '../data/types'

const PAGE_SIZE = 24 // results-list data-page-size

// Mock sorts over the local list: no sales data (bestsellers keep list order); newest reverses list order as a stand-in.
function sortProducts(list: Product[], sort: string) {
  const out = [...list]
  if (sort === 'most-reviewed') out.sort((a, b) => (b.reviewCount ?? 0) - (a.reviewCount ?? 0))
  if (sort === 'created-descending') out.reverse()
  if (sort === 'price-ascending') out.sort((a, b) => a.price - b.price)
  if (sort === 'price-descending') out.sort((a, b) => b.price - a.price)
  return out
}

// Category tabs: the live alt text ends with the category path ("... Face Care Toner Mist").
const inTab = (p: Product, tab: string) => tab === 'All' || !!p.alt?.slice(`piyonna ${p.title} Face Care `.length).startsWith(tab)

export default function Collection({ handle, categories }: { handle: string; categories: string[] }) {
  const data = getCollection(handle)
  return <CollectionView key={handle} handle={handle} data={data} categories={categories} />
}

// Exported for the search template, which shares the results-list section.
// categories: leaf names from GET /categories; they replace the options of the page's Categories group.
export function CollectionView({ handle, data, categories }: { handle: string; data: CollectionData; categories: string[] }) {
  const facets = useMemo(
    () => (data.facets ?? buildFacets(data.products)).map((f) => (f.key === 'category' ? { ...f, options: categories.map((c): [string] => [c]) } : f)).filter((f) => f.options.length),
    [data, categories],
  )
  const [selected, setSelected] = useState<Selected>({})
  const [sort, setSort] = useState(data.sorts[0][0])
  const [tab, setTab] = useState('All')
  const [shown, setShown] = useState(PAGE_SIZE)
  const drawer = useRef<HTMLDialogElement>(null)
  const more = useRef<HTMLSpanElement>(null)
  const list = useRef<HTMLDivElement>(null)

  const active = Object.values(selected).some((v) => v.length)
  const results = useMemo(() => sortProducts(applyFacets(data.products.filter((p) => inTab(p, tab)), selected), sort), [data, tab, selected, sort])
  const total = active || tab !== 'All' ? results.length : data.count

  const toggle = (key: string, value: string) => {
    setSelected((s) => ({ ...s, [key]: s[key]?.includes(value) ? s[key].filter((v) => v !== value) : [...(s[key] ?? []), value] }))
    setShown(PAGE_SIZE)
  }
  const clear = () => setSelected({})
  const changeTab = (t: string) => {
    setTab(t)
    setShown(PAGE_SIZE)
  }
  const changeSort = (v: string) => {
    setSort(v)
    setShown(PAGE_SIZE)
  }

  // infinite-scroll="true": load the next page when the sentinel after the grid comes into view.
  useEffect(() => {
    if (shown >= results.length) return
    const io = new IntersectionObserver((es) => es.some((e) => e.isIntersecting) && setShown((n) => n + PAGE_SIZE), { rootMargin: '400px' })
    io.observe(more.current!)
    return () => io.disconnect()
  }, [shown, results.length])

  const facetProps = { selected, onToggle: toggle }
  const count = (weight: string) => (
    <div className="inline-flex h-11 shrink-0 items-center">
      <strong className="typo-14-semibold mr-1 text-semantic-text-primary">Products</strong>
      <span className={`${weight} text-semantic-text-tertiary`} title="Product count">({total})</span>
    </div>
  )
  const chips = facets.map((f): [string, number] => [f.label, selected[f.key]?.length ?? 0])

  return (
    <>
      {data.landing && <Landing sections={data.landing} />}
      {data.brand && <BrandHeader {...data.brand} />}
      {data.tabs && <CategoryHeader {...data.tabs} active={tab} onTab={changeTab} />}
      <div ref={list} className={`scroll-mt-[var(--facets-top)] min-[1025px]:flex ${data.tabs ? '[--facets-top:calc(var(--header-height,0px)+202px)]' : '[--facets-top:calc(var(--header-height,0px)+98px)]'}`}>
        <a className="sr-only focus:not-sr-only focus:[clip:auto] focus:fixed focus:top-2 focus:left-2 focus:z-[1000] focus:bg-white focus:px-6 focus:py-4 focus:text-black focus:outline-2 focus:outline-black" href="#ResultsList">Skip to results list</a>
        <div
          className={`hidden min-[1025px]:sticky min-[1025px]:top-[var(--facets-top)] min-[1025px]:flex min-[1025px]:h-[calc(100vh-var(--facets-top))] min-[1025px]:w-[374px] min-[1025px]:flex-none min-[1025px]:flex-col min-[1025px]:self-start ${data.tabs ? '' : 'pt-[3px]'}`}
          aria-label="Filters"
        >
          {/* Live hides the one-value Brands group in the sidebar of brand pages (the drawer keeps it). */}
          <FacetList {...facetProps} facets={data.brand ? facets.filter((f) => f.key !== 'brand') : facets} idPrefix="facet-desktop" />
          <FacetActions desktop count={total} onClear={clear} onResults={() => list.current!.scrollIntoView()} />
        </div>
        <div className="min-[1025px]:flex min-[1025px]:min-w-0 min-[1025px]:flex-1 min-[1025px]:flex-col min-[1025px]:pt-3 min-[1025px]:pl-4">
          <div className={`hidden items-center justify-between gap-[14.4px] min-[1025px]:flex ${data.tabs || handle === 'search' ? 'py-2' : ''}`}>
            {count('typo-14-medium')}
            <SortingFilter sorts={data.sorts} value={sort} onChange={changeSort} />
          </div>
          <div className="mt-4 flex flex-col gap-1 md:pb-3 min-[1025px]:hidden">
            <div className="-mx-4 flex gap-2 overflow-x-auto px-4 [scrollbar-width:none]">
              {active && (
                <button type="button" className="flex h-10 w-10 shrink-0 cursor-pointer items-center justify-center border border-solid border-[#d3d3d3] bg-white hover:bg-[#f5f5f5]" aria-label="Clear all" onClick={clear}>
                  <Icon name="refresh" size={16} />
                </button>
              )}
              {chips.map(([label, n]) => (
                <button
                  key={label}
                  type="button"
                  className={`typo-14-medium inline-flex h-10 shrink-0 cursor-pointer items-center gap-1 pr-3 pl-4 whitespace-nowrap ${n ? 'bg-[rgba(0,0,0,0.81)] text-white' : 'border border-solid border-[#d3d3d3] text-black'}`}
                  onClick={() => drawer.current!.showModal()}
                >
                  {label}
                  {n > 0 && <span className="font-bold text-[#ff6634]">{n}</span>}
                  <Icon name="caret" size={16} />
                </button>
              ))}
            </div>
            <div className="flex items-center justify-between">
              {count('typo-14-regular')}
              <SortingFilter sorts={data.sorts} value={sort} onChange={changeSort} className="shrink-0" />
            </div>
          </div>
          <dialog
            ref={drawer}
            onClick={(e) => e.target === e.currentTarget && drawer.current!.close()}
            className="fixed inset-0 m-0 ml-auto h-dvh max-h-dvh w-dvw max-w-full flex-col overflow-hidden border-0 bg-white p-0 shadow-[0_4px_20px_rgba(0,0,0,0.15)] backdrop:bg-[rgba(0,0,0,0.15)] open:flex open:animate-[pona-slide-in-right_0.125s_ease-in-out] open:backdrop:animate-[pona-backdrop-dim_0.125s_ease-in-out_forwards] md:w-[400px]"
            aria-labelledby="filters-drawer-heading"
          >
            <div className="relative flex min-h-[52px] flex-none items-center justify-center border-b border-solid border-semantic-divider-thin">
              <h2 id="filters-drawer-heading" className="typo-18-bold text-semantic-text-primary">Filter</h2>
              <button className="absolute top-0 right-2 bottom-0 my-auto flex h-10 w-10 cursor-pointer items-center justify-center text-black hover:opacity-80" type="button" aria-label="Close" onClick={() => drawer.current!.close()}>
                <Icon name="close" size={28} />
              </button>
            </div>
            <div className="relative min-h-0 flex-1 overflow-x-hidden overflow-y-auto [scrollbar-width:none]">
              <FacetList {...facetProps} facets={facets} idPrefix="facet-drawer" drawer />
            </div>
            <FacetActions count={total} onClear={clear} onResults={() => drawer.current!.close()} />
          </dialog>
          <div className="-mx-4 min-[1025px]:mx-0">
            <ul id="ResultsList" className="m-0 grid scroll-mt-[var(--facets-top)] list-none grid-cols-2 gap-x-[2px] gap-y-6 p-0 md:grid-cols-3">
              {results.slice(0, shown).map((p) => (
                <li key={p.id}>
                  <ProductCard product={p} infoClass="pl-[14px] pr-[10px]" />
                </li>
              ))}
            </ul>
            {results.length === 0 && <p className="typo-16-regular py-20 text-center text-semantic-text-tertiary">No products found.</p>}
            <span ref={more} className="block"></span>
          </div>
        </div>
      </div>
      <div className="h-[var(--h)] min-[750px]:h-[var(--h-pc)]" style={{ '--h': `${data.spacer.mobile}px`, '--h-pc': `${data.spacer.desktop}px` } as React.CSSProperties}></div>
      {data.guestCta && (
        <section className="min-[750px]:hidden">
          <div className="fixed inset-x-0 bottom-0 z-[8] flex flex-col items-center gap-2 border-t border-solid border-semantic-border-primary bg-white px-4 pt-2 pb-[calc(8px+env(safe-area-inset-bottom,0px))]">
            <Link href={`/customer_authentication/login?return_to=${encodeURIComponent(`/collections/${handle}`)}&locale=en&ui_hint=full`} className="typo-16-bold flex min-h-[50px] w-full items-center justify-center bg-semantic-fill-strong px-5 py-2 text-center text-semantic-text-strong-inverse no-underline">
              Log In / Sign Up
            </Link>
            <p className="typo-12-medium w-full text-center text-semantic-text-tertiary">Sign up and see your member benefits right away.</p>
          </div>
          {/* Reserves the fixed bar's height. */}
          <div className="h-[calc(93px+env(safe-area-inset-bottom,0px))]" aria-hidden="true"></div>
        </section>
      )}
    </>
  )
}
