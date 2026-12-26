import Link from 'next/link'
import type { CardProduct } from '../data/types'
import { euro, won } from '../data/format'

// Mirrors the live product-card-v2 snippet, styled with utilities only.
// infoClass: live uses 'pl-[14px] pr-[10px]' (collection grid) and 'pl-0 pr-[24px]' (carousels: the theme forces that padding inside them).
export default function ProductCard({ product: p, infoClass = 'px-0 md:pl-[14px] md:pr-[10px]' }: { product: CardProduct; infoClass?: string }) {
  const discount = p.discountPercent ?? (p.compareAtPrice && p.compareAtPrice > p.price ? Math.max(1, Math.round((1 - p.price / p.compareAtPrice) * 100)) : 0)
  const money = p.currency === 'KRW' ? won : euro
  const muted = p.soldOut ? 'text-palette-gray-400' : ''
  return (
    <div className="block w-full" data-product-id={p.id}>
      {/* prefetch off: prefetching runs the product page's generateMetadata, one API call per visible card. */}
      <Link href={`/products/${p.handle}`} prefetch={false} className="relative block no-underline" draggable={false}>
        <div className="relative block">
          <div className="absolute top-0 left-0 w-full h-full pointer-events-none bg-[rgba(0,0,0,0.02)]"></div>
          <div className="block overflow-hidden">
            <div className="overflow-hidden aspect-[var(--aspect-ratio,1)]" style={{ '--aspect-ratio': p.aspectRatio } as React.CSSProperties}>
              <img src={p.image} alt={p.alt ?? p.title} loading="lazy" className={`block w-full h-full max-w-full object-cover ${p.soldOut ? 'opacity-50' : ''}`} />
            </div>
          </div>
          <div className="absolute h-[16px] left-[14px] bottom-[14px] z-2 flex gap-[3px] items-center hidden"></div>
          {p.badge && (
            <div className="absolute top-0 left-0 z-1">
              <div className="typo-12-semibold px-[8px] h-[26px] flex items-center bg-semantic-fill-strong text-semantic-static-white">{p.badge}</div>
            </div>
          )}
        </div>
        <div className="h-[16px]"></div>
        <div className={infoClass}>
          {p.vendor && (
            <>
              <div className={`typo-14-semibold leading-[21px]! ${muted || 'text-semantic-text-strong'}`}>{p.vendor}</div>
              <div className="h-[3px]"></div>
            </>
          )}
          <span className={`typo-14-regular line-clamp-2 ${muted || 'text-semantic-text-primary'}`}>{p.title}</span>
          <div className="h-[3px]"></div>
          <p className="m-0 empty:hidden h-[21px] text-semantic-text-tertiary typo-14-regular">{p.category}</p>
          <div className="h-[14px]"></div>
          <div className="typo-18-bold text-semantic-text-strong">
            {p.memberPrice !== undefined ? (
              <div className="flex flex-col">
                <div className="flex flex-wrap items-baseline gap-x-[6px]">
                  <span className="typo-18-bold text-semantic-text-strong">{money(p.price)}</span>
                  {p.compareAtPrice && <span className="typo-12-regular text-semantic-text-tertiary line-through">{money(p.compareAtPrice)}</span>}
                </div>
                <div className={`flex flex-wrap items-baseline gap-x-[6px] ${p.memberLabel === 'Member Deal' ? 'text-[#F65AC6]' : 'text-semantic-accent-coral-primary'}`}>
                  <span className="typo-18-bold">{money(p.memberPrice)}</span>
                  <span className="typo-12-medium">{p.memberLabel ?? 'Member Price'}</span>
                </div>
              </div>
            ) : discount > 0 ? (
              <>
                <div className="flex gap-[6px] mb-[2px]">
                  <span className="typo-12-semibold text-semantic-accent-coral-primary">-{discount}%</span>
                  <span className="typo-12-regular text-semantic-text-tertiary line-through">{money(p.compareAtPrice!)}</span>
                </div>
                <div className="typo-18-bold text-semantic-accent-coral-primary">{money(p.price)}</div>
              </>
            ) : (
              <div className="typo-18-bold text-semantic-text-strong h-[25px]">{money(p.price)}</div>
            )}
          </div>
          {p.unit && (
            <>
              <div className="h-[2px]"></div>
              <div className="typo-12-regular text-semantic-text-tertiary h-[18px] truncate">{p.unit}</div>
            </>
          )}
          <div className="h-[4px]"></div>
          {p.rating !== undefined && (
            <>
              <div className="flex items-center h-[18px] typo-12-medium text-semantic-text-primary">
                <div className="w-[14px] h-[14px] flex relative right-[2px] top-0 shrink-0">
                  <span className="flex justify-center items-center pointer-events-none w-[14px] min-w-[14px] h-[14px] min-h-[14px]" aria-hidden="true">
                    <svg className="block max-w-full" xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 14 14" fill="none">
                      <path d="M7 2.1875L8.54294 5.31383L11.993 5.81516L9.49652 8.24867L10.0859 11.6848L7 10.0625L3.91413 11.6848L4.50348 8.24867L2.00695 5.81516L5.45706 5.31383L7 2.1875Z" fill="currentColor" />
                    </svg>
                  </span>
                </div>
                <span className="typo-12-medium text-semantic-text-primary mr-[2px] shrink-0">{p.rating.toFixed(1)}</span>
                <span className="typo-12-medium text-semantic-text-primary truncate">({p.reviewCount?.toLocaleString('en-US')} reviews)</span>
              </div>
              <div className="h-[14px]"></div>
            </>
          )}
          {p.tag && (
            <div className="flex flex-wrap items-center gap-[6px] min-w-0">
              <div className="inline-flex min-w-0 max-w-full items-center rounded-[2px] h-[24px] px-[8px] truncate bg-[rgba(242,214,230,0.5)]" style={{ background: p.tag.background }}>
                <span className="typo-11-semibold text-semantic-text-strong" style={{ color: p.tag.color }}>{p.tag.label}</span>
              </div>
            </div>
          )}
        </div>
      </Link>
    </div>
  )
}
