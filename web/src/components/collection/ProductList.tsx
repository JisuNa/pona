'use client'

import { useEffect, useRef, useState, useTransition } from 'react'
import { useRouter } from 'next/navigation'
import ProductCard from '../ProductCard'
import SortingFilter from './SortingFilter'
import { productSorts, toCard, type ProductPage } from '../../data/catalog'

// path: the page's own path, e.g. /categories/1; /api{path}/products serves the further pages.
type Props = { path: string; sort: string; first: ProductPage }

// Products of a category or brand from the API. The sort lives in the URL and the route keys this list by path and sort,
// so a new sort starts from a fresh server-rendered first page and unmounting aborts the old list's page load.
export default function ProductList({ path, sort, first }: Props) {
  const router = useRouter()
  const [sorting, startSorting] = useTransition()
  const [items, setItems] = useState(first.items)
  const [last, setLast] = useState(first) // last loaded page
  const [failed, setFailed] = useState(false)
  const grid = useRef<HTMLUListElement>(null)
  const more = useRef<HTMLSpanElement>(null)
  const nextPage = last.page + 1
  const waiting = nextPage < last.totalPages && !failed

  // Load the next page when the sentinel after the grid comes into view. A failure stops this until the visitor retries.
  useEffect(() => {
    if (!waiting) return
    const abort = new AbortController()
    const load = async () => {
      try {
        const res = await fetch(`/api${path}/products?sort=${sort}&page=${nextPage}`, { signal: abort.signal })
        if (!res.ok) throw new Error(`Page ${nextPage} failed: ${res.status}`)
        const page: ProductPage = await res.json()
        // Pages shift when products change between two loads, so an item can come back.
        setItems((prev) => [...prev, ...page.items.filter((p) => !prev.some((q) => q.id === p.id))])
        setLast(page)
      } catch {
        if (!abort.signal.aborted) setFailed(true)
      }
    }
    const io = new IntersectionObserver(
      (es) => {
        if (!es.some((e) => e.isIntersecting)) return
        io.disconnect()
        load()
      },
      { rootMargin: '400px' },
    )
    io.observe(more.current!)
    return () => {
      io.disconnect()
      abort.abort()
    }
  }, [waiting, path, sort, nextPage])

  const changeSort = (v: string) => startSorting(() => router.replace(`${path}?sort=${v}`, { scroll: false }))

  const retry = () => {
    // The button goes away: keep the keyboard position right before the products about to load.
    grid.current!.lastElementChild?.querySelector('a')?.focus({ preventScroll: true })
    setFailed(false)
  }

  return (
    <>
      <div className="flex items-center justify-between py-2">
        <div className="inline-flex h-11 shrink-0 items-center">
          <strong className="typo-14-semibold mr-1 text-semantic-text-primary">Products</strong>
          <span className="typo-14-medium text-semantic-text-tertiary" title="Product count">({last.totalElements})</span>
        </div>
        <SortingFilter sorts={productSorts} value={sort} onChange={changeSort} />
      </div>
      <div className={`-mx-4 min-[1025px]:mx-0 ${sorting ? 'opacity-50' : ''}`} aria-busy={sorting}>
        <ul ref={grid} className="m-0 grid list-none grid-cols-2 gap-x-[2px] gap-y-6 p-0 md:grid-cols-3 min-[1025px]:grid-cols-4">
          {items.map((p) => (
            <li key={p.id}>
              <ProductCard product={toCard(p)} infoClass="pl-[14px] pr-[10px]" />
            </li>
          ))}
        </ul>
        {last.totalElements === 0 && <p className="typo-16-regular py-20 text-center text-semantic-text-tertiary">No products found.</p>}
        <span ref={more} className="block"></span>
        {failed && (
          <div role="alert" className="flex flex-col items-center gap-3 py-10">
            <p className="typo-14-regular text-semantic-text-tertiary">Could not load more products.</p>
            <button type="button" onClick={retry} className="typo-14-semibold h-11 cursor-pointer border border-solid border-semantic-border-strong px-6 text-semantic-text-strong">
              Try again
            </button>
          </div>
        )}
      </div>
      <div className="h-[72px] min-[750px]:h-[50px]"></div>
    </>
  )
}
