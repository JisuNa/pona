'use client'

import { useRef } from 'react'
import Link from 'next/link'
import { placeholder } from '../../data/mock'
import type { PdpProduct } from '../../data/products'
import type { Product } from '../../data/types'
import ProductCard from '../ProductCard'
import useScrollNav from '../home/useScrollNav'
import { Drawer } from './Dialogs'
import { Icon } from './Icon'

// Styles for the product copy, which arrives as HTML (h3, p, ul from our own product data).
const richText = [
  'typo-16-regular text-[rgb(0_0_0/0.81)]',
  '[&_h3]:mb-[8px] [&_h3]:text-[18px] [&_h3]:font-bold [&_h3]:leading-[136%] [&_h3]:tracking-[0.27px] [&_h3]:text-semantic-text-strong',
  '[&_p]:mb-[14px] [&_p]:text-semantic-text-strong',
  '[&_ul]:mb-[14px] [&_ul]:pl-[24px] [&_ul]:list-none [&_li]:relative [&_li]:mb-[4px]',
  "[&_li]:before:content-[''] [&_li]:before:absolute [&_li]:before:left-[-12px] [&_li]:before:top-[11px] [&_li]:before:size-[2px] [&_li]:before:rounded-full [&_li]:before:bg-semantic-text-strong",
].join(' ')

// Row + right-side drawer (description / usage tips / ingredients).
export function InfoDrawer({ id, title, html, first }: { id: string; title: string; html: string; first?: boolean }) {
  const dlg = useRef<HTMLDialogElement>(null)
  return (
    <>
      <div className={`h-[56px] -mx-[16px] px-[16px] border-solid border-semantic-fill-secondary ${first ? 'md:border-t-[1px]' : 'border-t-[1px]'}`}>
        <button className="flex items-center justify-between w-full h-full text-left" type="button" aria-haspopup="dialog" onClick={() => dlg.current?.showModal()}>
          <span className="typo-16-bold text-semantic-text-strong">{title}</span>
          <Icon name="chevron-right" size={20} color="var(--color-semantic-icon-strong)" />
        </button>
      </div>
      <Drawer ref={dlg} id={id} title={title}>
        <div className="shrink-0 h-[1px] bg-semantic-divider"></div>
        <div className={`flex-1 overflow-y-auto overflow-x-hidden px-[16px] py-[20px] ${richText}`} dangerouslySetInnerHTML={{ __html: html }} />
      </Drawer>
    </>
  )
}

export function Banner({ banner }: { banner: NonNullable<PdpProduct['banner']> }) {
  return (
    <Link href={banner.href} className="block -mx-[16px]" aria-label="image link">
      <picture>
        <source media="(min-width: 768px)" srcSet={banner.desktop} />
        <img src={banner.mobile} alt="" loading="lazy" decoding="async" className="block w-full h-auto" />
      </picture>
    </Link>
  )
}

// Placeholder logos of varying width (200px high).
const LOGOS = [312, 320, 292, 260, 368, 200, 432, 248, 400, 296].map((w, i) => ({ src: placeholder(`Brand ${i + 1}`, '#b8b8b8', w, 200), w }))

export function BrandWall() {
  const half = (hidden: boolean) => (
    <ul className={`flex items-center gap-4 m-0 p-0 list-none ${hidden ? 'ml-4' : ''}`} aria-hidden={hidden || undefined}>
      {LOGOS.map(({ src, w }) => (
        <li key={src} className="flex-none h-[50px] overflow-hidden bg-semantic-background-surface">
          <img className="block w-auto max-w-none h-[50px] object-contain" src={src} width={w} height={200} loading="lazy" alt="" />
        </li>
      ))}
    </ul>
  )
  return (
    <section className="h-[112px] -mx-[16px] mb-[12px] border-y-[8px] border-solid border-semantic-divider">
      <Link href="/pages/brand" className="h-full w-full pl-4 flex items-center justify-between gap-[28px] no-underline">
        <div className="flex-none flex flex-col gap-[4px]">
          <span className="flex items-center gap-[2px] text-semantic-text-strong">
            <span className="typo-20-semibold">Shop by brands</span>
            <Icon name="chevron-right_extra-bold" size={20} />
          </span>
          <p className="m-0 typo-13-regular text-semantic-text-secondary">Explore all our brands</p>
        </div>
        <div className="flex-1 min-w-0 relative flex justify-end">
          <div className="absolute z-1 left-[-1px] md:left-auto md:right-[360px] w-[40px] h-full bg-[linear-gradient(270deg,rgba(255,255,255,0),#fff_66.35%)]"></div>
          <div className="absolute z-1 right-0 hidden md:block w-[40px] h-full bg-[linear-gradient(90deg,rgba(255,255,255,0),#fff_66.35%)]"></div>
          <div className="relative flex-1 max-w-[400px] overflow-hidden">
            <div className="flex w-max animate-[pdp-brand-marquee_40s_linear_infinite] motion-reduce:animate-none">
              {half(false)}
              {half(true)}
            </div>
          </div>
        </div>
      </Link>
    </section>
  )
}

const gradient = 'hidden lg:block absolute inset-y-0 w-[64px] z-2 pointer-events-none transition-opacity duration-300'
const nav =
  'hidden lg:flex items-center justify-center absolute top-[calc(50%-17px)] z-3 size-[34px] rounded-[10px] border border-solid border-semantic-border-secondary bg-semantic-background-elevated shadow-[0_2px_6px_rgba(0,0,0,0.05)] text-semantic-icon-teritary transition-opacity duration-300'

export function ProductCarousel({ title, seeMoreHref, products }: { title: string; seeMoreHref?: string; products: Product[] }) {
  const box = useRef<HTMLDivElement>(null)
  const { atStart, atEnd } = useScrollNav(box)
  const scroll = (dir: number) => box.current?.scrollBy({ left: dir * box.current.clientWidth * 0.8, behavior: 'smooth' })

  return (
    <section className="w-full mb-[40px]">
      <div className="h-[54px] mb-[4px] flex items-center pb-1">
        <h2 className="m-0 typo-20-semibold text-semantic-text-primary">{title}</h2>
      </div>
      <div className="relative -mx-[16px]">
        <div className="overflow-x-auto overflow-y-hidden px-[16px] scroll-smooth [scrollbar-width:none]" ref={box}>
          <div className="inline-flex align-top gap-[2px]">
            {products.map((pr) => (
              <div key={pr.id} className="flex-none w-[calc((100vw-32px)/2.3)] min-w-[164px] min-[750px]:w-[180px]">
                <ProductCard product={pr} infoClass="pl-0 pr-[24px]" />
              </div>
            ))}
          </div>
        </div>
        <div className={`${gradient} left-0 bg-[linear-gradient(270deg,rgba(255,255,255,0),rgba(255,255,255,0.7),#fff)] ${atStart ? 'opacity-0' : ''}`}></div>
        <div className={`${gradient} right-0 bg-[linear-gradient(270deg,#fff,rgba(255,255,255,0.7),rgba(255,255,255,0))] ${atEnd ? 'opacity-0' : ''}`}></div>
        <button className={`${nav} left-[16px] ${atStart ? 'opacity-0 pointer-events-none' : ''}`} type="button" aria-label="Previous" disabled={atStart} onClick={() => scroll(-1)}>
          <Icon name="chevron-left" size={24} />
        </button>
        <button className={`${nav} right-[16px] ${atEnd ? 'opacity-0 pointer-events-none' : ''}`} type="button" aria-label="Next" disabled={atEnd} onClick={() => scroll(1)}>
          <Icon name="chevron-right" size={24} />
        </button>
      </div>
      {seeMoreHref && (
        <Link href={seeMoreHref} className="flex justify-center items-center h-[50px] mt-[24px] border border-solid border-semantic-border-secondary no-underline typo-16-bold text-semantic-text-primary">
          See more
        </Link>
      )}
      <div className="h-[20px]"></div>
    </section>
  )
}
