'use client'

import { useRef } from 'react'
import ProductCard from '../ProductCard'
import type { Product } from '../../data/types'
import { ChevronLeft, ChevronRight, GRADIENT, GRADIENT_LEFT, GRADIENT_RIGHT, NAV, NAV_HIDDEN, NO_SCROLLBAR } from '../home/icons'
import useScrollNav from '../home/useScrollNav'

// piyonna_product_carousel section (untitled on the live collection pages).
export default function ProductCarousel({ products }: { products: Product[] }) {
  const box = useRef<HTMLDivElement>(null)
  const { atStart, atEnd } = useScrollNav(box)
  // Pages by the visible width, landing on a slide edge (180px slide + 2px gap; the arrows only show at that size),
  // also when paging back from the end, which is not a slide edge.
  const page = (dir: number) => {
    const el = box.current!
    el.scrollTo({ left: (Math.ceil(el.scrollLeft / 182 - 0.01) + dir * Math.floor((el.clientWidth - 16) / 182)) * 182 })
  }

  return (
    <section className="pt-5 pb-10">
      <div className="relative -mx-4">
        <div ref={box} className={`overflow-x-auto overflow-y-hidden scroll-smooth px-4 pt-1 min-[1025px]:pr-0 ${NO_SCROLLBAR}`}>
          <div className="inline-flex min-w-full gap-[2px] align-top">
            {products.map((p) => (
              <div className="w-[150px] flex-none min-[750px]:w-[180px]" key={p.id}>
                <ProductCard product={p} infoClass="pl-0 pr-[24px]" />
              </div>
            ))}
          </div>
        </div>
        <div className={`${GRADIENT} lg:-left-4 ${GRADIENT_LEFT} ${atStart ? 'lg:opacity-0' : ''}`}></div>
        <div className={`${GRADIENT} lg:-right-4 ${GRADIENT_RIGHT} ${atEnd ? 'lg:opacity-0' : ''}`}></div>
        <button className={`${NAV} lg:left-4 ${atStart ? NAV_HIDDEN : ''}`} type="button" aria-label="Previous" disabled={atStart} onClick={() => page(-1)}>
          <ChevronLeft />
        </button>
        <button className={`${NAV} lg:right-4 ${atEnd ? NAV_HIDDEN : ''}`} type="button" aria-label="Next" disabled={atEnd} onClick={() => page(1)}>
          <ChevronRight />
        </button>
      </div>
      <div className="h-5"></div>
    </section>
  )
}
