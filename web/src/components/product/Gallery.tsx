'use client'

import { useRef, useState } from 'react'
import type { PdpProduct } from '../../data/products'
import { Drawer } from './Dialogs'
import { Icon } from './Icon'

const widths = [375, 550, 750, 1000, 1200]
const sized = (src: string, w: number) => `${src}${src.includes('?') ? '&' : '?'}width=${w}`
const srcset = (src: string, ws: number[]) => ws.map((w) => `${sized(src, w)} ${w}w`).join(', ')

const arrow = 'flex items-center justify-center size-[40px] p-[4px] pointer-events-auto opacity-0 transition-opacity duration-200 group-hover/gallery:opacity-100 group-focus-within/gallery:opacity-100'
const arrowBox = 'flex items-center justify-center size-[32px] rounded-[8px] bg-[rgba(0,0,0,0.15)]'

export default function Gallery({ p }: { p: PdpProduct }) {
  const scroller = useRef<HTMLDivElement>(null)
  const modal = useRef<HTMLDialogElement>(null)
  const [current, setCurrent] = useState(0)
  const n = p.images.length

  const go = (i: number) => {
    const el = scroller.current
    if (el) el.scrollTo({ left: ((i + n) % n) * el.clientWidth, behavior: 'smooth' })
  }
  const onScroll = () => {
    const el = scroller.current
    if (el) setCurrent(Math.round(el.scrollLeft / el.clientWidth))
  }

  return (
    <div>
      <div className="group/gallery relative w-full">
        <div ref={scroller} onScroll={onScroll} tabIndex={-1} className="flex w-full overflow-x-scroll overflow-y-hidden snap-x snap-mandatory scroll-smooth motion-reduce:scroll-auto [scrollbar-width:none] cursor-grab">
          {p.images.map((img, i) => (
            <div key={img.src} aria-hidden={i !== current} className="relative w-full shrink-0 snap-center snap-always aspect-square overflow-hidden">
              <img src={sized(img.src, 1200)} alt={p.imageAlt} srcSet={srcset(img.src, widths)} width={img.width} height={img.height} loading={i === 0 ? 'eager' : 'lazy'} className="block w-full h-full object-cover" sizes="(min-width: 768px) 50vw, 100vw" />
              <div className="absolute inset-0 bg-[rgba(0,0,0,0.02)]"></div>
            </div>
          ))}
        </div>
        <div className="absolute inset-0 z-1 hidden md:flex items-center justify-between px-[12px] pointer-events-none">
          <button type="button" className={arrow} aria-label="Previous slide" onClick={() => go(current - 1)}>
            <span className={arrowBox}><Icon name="caret" size={24} color="#fff" className="rotate-[90deg]" /></span>
          </button>
          <button type="button" className={arrow} aria-label="Next slide" onClick={() => go(current + 1)}>
            <span className={arrowBox}><Icon name="caret" size={24} color="#fff" className="rotate-[-90deg]" /></span>
          </button>
        </div>
        <button type="button" className="absolute bottom-[3px] right-[3px] z-1 py-[16px] pl-[16px] pr-[14px]" aria-label="View all images" onClick={() => modal.current?.showModal()}>
          <span className="flex h-[26px] pl-[12px] pr-[8px] items-center gap-[3px] rounded-[13px] bg-[rgba(0,0,0,0.15)] text-semantic-text-strong-inverse">
            <span className="typo-13-semibold">{current + 1}</span>
            <span className="typo-13-medium">/</span>
            <span className="typo-13-medium">{n}</span>
            <Icon name="chevron-right" size={14} />
          </span>
        </button>
      </div>
      <Drawer ref={modal} id="product-media-modal">
        <div className="flex-1 overflow-y-auto pb-[58px]">
          {p.images.map((img) => (
            <div key={img.src} className="w-full aspect-square overflow-hidden mb-[2px]">
              <img src={sized(img.src, 1600)} alt={p.imageAlt} srcSet={srcset(img.src, [...widths, 1600])} loading="lazy" className="block w-full h-full object-cover object-center" sizes="(min-width: 768px) 480px, 100vw" />
            </div>
          ))}
        </div>
      </Drawer>
    </div>
  )
}
