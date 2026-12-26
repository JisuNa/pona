'use client'

import { useEffect, useRef, useState } from 'react'
import { usePathname } from 'next/navigation'
import { announcement, cartCoupon, categories } from '../../data/navigation'

export type AnnouncementVariant = 'marquee' | 'coupon' | 'none'

// Live picks the bar per template: the coupon bar on category pages and collections, products and search; no bar on the
// help/info pages, policies and 404; the shipping marquee everywhere else (home, sale/brand collections, brand, blogs).
function variantFor(path: string): AnnouncementVariant {
  if (path.startsWith('/products/') || path.startsWith('/categories/') || path.startsWith('/search') || categories.some((c) => path === `/collections/${c.handle}`)) return 'coupon'
  if (path.startsWith('/policies/') || path.startsWith('/pages/')) return 'none'
  return 'marquee'
}

function CouponBar() {
  return (
    <div className="flex h-[36px] items-center justify-center bg-[#F0D9E9]">
      <span className="typo-12-medium text-semantic-text-primary">
        {cartCoupon.text}
        <strong className="typo-12-bold ml-[10px] underline">
          Code :{' '}
          <button type="button" className="ml-[-8px] inline-block cursor-pointer p-2 underline" onClick={() => navigator.clipboard?.writeText(cartCoupon.code)}>
            {cartCoupon.code}
          </button>
        </strong>
      </span>
    </div>
  )
}

const Item = () => (
  <div className="flex shrink-0 items-center gap-[6px]">
    <img className="flex size-4 shrink-0 items-center object-contain" src={announcement.icon} alt="" width="16" height="16" loading="lazy" />
    <span className="typo-12-semibold text-semantic-text-primary">{announcement.text}</span>
  </div>
)

// Content row; marquee mode (group data-marquee on the bar) scrolls it together with its clone.
const content = 'flex h-full shrink-0 items-center justify-center gap-5 whitespace-nowrap group-data-[marquee=true]:justify-start group-data-[marquee=true]:pe-5 group-data-[marquee=true]:animate-[pona-marquee_20s_linear_infinite] group-hover:[animation-play-state:paused]'

export default function AnnouncementBar({ variant }: { variant?: AnnouncementVariant }) {
  const path = usePathname()
  const v = variant ?? variantFor(path)
  if (v === 'none') return <div data-announcement="none"></div>
  if (v === 'coupon') return <div className="fixed inset-x-0 top-0 z-8 bg-white"><CouponBar /></div>
  return <MarqueeBar />
}

function MarqueeBar() {
  const innerRef = useRef<HTMLDivElement>(null)
  const contentRef = useRef<HTMLDivElement>(null)
  const [marquee, setMarquee] = useState(false)

  // Like announcement-bar-marquee.js: scroll only when the message overflows the bar.
  useEffect(() => {
    const check = () => setMarquee(contentRef.current!.scrollWidth > innerRef.current!.clientWidth)
    check()
    window.addEventListener('resize', check)
    return () => window.removeEventListener('resize', check)
  }, [])

  return (
    <div className="fixed inset-x-0 top-0 z-8 bg-white">
      <aside className="relative h-9 overflow-hidden">
        <div
          ref={innerRef}
          className="group flex h-full items-center justify-center overflow-hidden whitespace-nowrap bg-[#F0D9E9] data-[marquee=true]:justify-start"
          data-marquee={marquee ? 'true' : undefined}
        >
          <div ref={contentRef} className={content}>
            <Item />
          </div>
          <div className={`hidden group-data-[marquee=true]:flex ${content}`} aria-hidden="true">
            <Item />
          </div>
        </div>
      </aside>
    </div>
  )
}
