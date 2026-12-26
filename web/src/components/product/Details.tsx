'use client'

import { Fragment, useEffect, useRef, useState } from 'react'
import Link from 'next/link'
import type { PdpProduct } from '../../data/products'
import { ShipmentTimer } from './Countdown'
import { Sheet } from './Dialogs'
import { Icon, RawSvg, Stars } from './Icon'
import { FLAGS } from './flags'

const openReviews = () => (document.getElementById('reviews-drawer') as HTMLDialogElement | null)?.showModal()

// Speech bubble under the rating: "98% of buyers in Korea are satisfied." with the percentage in bold.
function Satisfaction({ text }: { text: string }) {
  const [percent, ...rest] = text.split(' ')
  return (
    <div className="relative w-fit mt-2 before:content-[''] before:absolute before:top-[-5px] before:left-[16px] before:size-[12px] before:rounded-tl-[3px] before:rotate-45 before:bg-semantic-accent-coral-background">
      <div className="relative flex items-start gap-[6px] py-2 px-[12px] rounded-[10px] bg-semantic-accent-coral-background">
        <span className="flex items-center shrink-0">
          <img className="block size-[20px] rounded-full" src={FLAGS.KR.src} width={20} height={20} alt={FLAGS.KR.alt} />
          <Icon name="smile" size={20} className="ml-[-3px]" />
        </span>
        <span className="typo-12-medium text-semantic-text-strong">
          <strong className="typo-12-bold">{percent}</strong> {rest.join(' ')}
        </span>
      </div>
    </div>
  )
}

function MemberPrice({ p }: { p: PdpProduct }) {
  const sheet = useRef<HTMLDialogElement>(null)
  return (
    <>
      <div className="flex flex-col gap-[2px]">
        <span className="typo-13-regular text-semantic-text-tertiary line-through">{p.compareAtPrice}</span>
        <div className="flex items-center gap-[4px] typo-17-bold text-semantic-text-primary">
          <span>{p.discount}</span>
          <span>{p.price}</span>
        </div>
        <div className="flex items-end gap-[6px]">
          <span className="shrink-0 whitespace-nowrap typo-24-bold text-[#F65AC6]">{p.memberPrice}</span>
          <div className="flex min-w-0 flex-1 items-end gap-[8px] pb-[4px]">
            <button type="button" className="flex shrink-0 items-center whitespace-nowrap typo-13-semibold text-[#F65AC6]" aria-haspopup="dialog" onClick={() => sheet.current?.showModal()}>
              Member Deal
              <Icon name="info" size={16} />
            </button>
            <span className="flex min-w-0 flex-1 items-center justify-end gap-[4px] whitespace-nowrap text-semantic-text-tertiary">
              <span className="typo-13-semibold">{p.unitSize}</span>
              <span className="truncate typo-13-regular">({p.unitPrice} / {p.unitPer})</span>
            </span>
          </div>
        </div>
      </div>
      <Sheet ref={sheet} id="member-deal-sheet" title="Member Deals">
        <p className="m-0">Limited-time deals, just for members. Membership is free, and deals apply automatically when you&apos;re logged in. No code needed.</p>
        <ul className="m-0 list-disc p-0 pl-[24px]">
          <li>Extra 10% off the current price.</li>
          <li>Member Price (20% off, up to €12 per order) also applies. It&apos;s already included in the price shown.</li>
          <li>You can also use other promo codes (e.g. Black Friday) at checkout. These aren&apos;t included in the price shown.</li>
          <li>See your final price in your cart or at checkout.</li>
        </ul>
      </Sheet>
    </>
  )
}

function SalePrice({ p }: { p: PdpProduct }) {
  return (
    <>
      <div className="flex items-center gap-[4px]">
        <span className="typo-13-semibold text-semantic-accent-coral-primary">{p.discount}</span>
        <span className="typo-13-regular text-semantic-text-tertiary line-through">{p.compareAtPrice}</span>
      </div>
      <div className="flex gap-[6px] items-end mt-[4px]">
        <span className="typo-28-bold text-semantic-accent-coral-primary">{p.price}</span>
        <span className="mb-[4px] typo-13-regular text-semantic-text-secondary">
          / {p.unitSize} <span className="ml-[4px]">({p.unitPrice} / {p.unitPer})</span>
        </span>
      </div>
    </>
  )
}

function ProductInfo({ p }: { p: PdpProduct }) {
  const r = p.reviews
  return (
    <div className="flex flex-col pt-[12px] md:pt-[16px]">
      {p.tag && (
        <>
          <div className="flex items-center gap-[6px] h-[24px] mb-[12px]">
            <Link href={p.tag.href} className="inline-flex items-center pl-[8px] pr-[6px] rounded-[2px] h-full no-underline" style={{ background: p.tag.background }}>
              <span className="typo-11-semibold pr-[2px]" style={{ color: p.tag.color }}>{p.tag.label}</span>
              <Icon name="chevron-right" size={12} color="#D190BC" />
            </Link>
          </div>
          <div className="mb-[12px] h-[1px] bg-[#F5F5F5] md:hidden"></div>
        </>
      )}
      <Link className="inline-flex items-center w-fit h-[24px] text-semantic-text-strong" href={p.vendorUrl}>
        <span className="typo-15-bold underline">{p.vendor}</span>
        <Icon name="chevron-right" size={16} color="var(--color-semantic-fill-strong)" />
      </Link>
      <h1 className="m-0 mt-[4px] line-clamp-2 typo-15-regular text-semantic-text-strong">{p.title}</h1>
      <div className="my-[10px] h-[1px] bg-[#F5F5F5]"></div>
      <div className="flex items-center h-[24px]">
        <button type="button" className="flex items-center gap-[2px]" onClick={openReviews}>
          <Stars rating={r?.rating ?? 0} />
          <span className={`typo-13-medium ml-[2px] underline ${r?.count ? 'text-semantic-text-strong' : 'text-palette-gray-400'}`}>
            {(r?.rating ?? 0).toFixed(1)} ({(r?.count ?? 0).toLocaleString('en')} reviews)
          </span>
        </button>
      </div>
      {p.aiSummary && <Satisfaction text={p.aiSummary.satisfaction} />}
      <div className="h-[20px]"></div>
      {p.memberPrice ? <MemberPrice p={p} /> : <SalePrice p={p} />}
      <span className="mt-[16px] mb-[20px] typo-12-regular text-semantic-text-tertiary">Customs duties and VAT included</span>
    </div>
  )
}

const word = (w: string) => (
  <span key={w} className="leading-[19.24px] h-[19.24px]">
    {w}
  </span>
)

function Shipment({ p, serverNow }: { p: PdpProduct; serverNow: number }) {
  const sheet = useRef<HTMLDialogElement>(null)
  return (
    <>
      <div className="mb-[20px] rounded-[14px] border border-solid border-semantic-border-secondary">
        <div className="flex items-center h-[52px] px-4 gap-2">
          <Icon name="truck" size={24} color="var(--color-semantic-text-primary)" />
          <p className="flex-1 m-0 typo-14-bold text-semantic-text-primary">Free shipping on orders over €60</p>
          <button
            className="shrink-0 flex items-center justify-center size-[20px] rounded-full transition-colors hover:bg-black/5"
            type="button"
            aria-haspopup="dialog"
            aria-label="Shipping information"
            onClick={() => sheet.current?.showModal()}
          >
            <Icon name="info" size={20} color="var(--color-semantic-icon-tertiary)" />
          </button>
        </div>
        <div className="h-[1px] w-full bg-semantic-border-secondary"></div>
        <div className="p-[14px]">
          <div className="flex items-start">
            <RawSvg name="bullet21" />
            <p className="m-0 typo-14-regular text-semantic-text-secondary">Estimated delivery within 7–15 business days</p>
          </div>
          {p.fedexOffer && (
            <>
              <div className="flex items-start mt-[6px]">
                <RawSvg name="bullet21" />
                <div className="flex flex-wrap items-center gap-x-[3px] typo-14-regular text-semantic-text-secondary">
                  {['Order', 'within'].map(word)}
                  <ShipmentTimer serverNow={serverNow} />
                  {"and we'll ship it the next business day from our warehouse in Korea.".split(' ').map(word)}
                </div>
              </div>
              <div className="flex flex-col mt-[12px] gap-[12px] p-[16px] rounded-[8px] border border-solid border-semantic-accent-coral-border bg-semantic-accent-coral-background">
                <div className="flex flex-col gap-[4px]">
                  <p className="m-0 flex flex-wrap items-center gap-x-[4px] typo-14-bold text-semantic-text-primary">
                    <span>Sign up for faster delivery with</span>
                    <RawSvg name="fedex" />
                  </p>
                  <p className="m-0 typo-14-regular text-semantic-text-secondary">Estimated delivery within 7 business days</p>
                </div>
                <a
                  href={`/customer_authentication/login?return_to=%2Fproducts%2F${p.handle}&locale=en&ui_hint=full`}
                  className="flex items-center justify-center h-[25px] no-underline typo-13-semibold text-semantic-text-strong-inverse bg-semantic-accent-coral-primary"
                >
                  Sign up for free
                </a>
              </div>
            </>
          )}
        </div>
      </div>
      <Sheet ref={sheet} id="shipping-info-sheet" title="Shipping Information">
        <ul className="m-0 p-0 list-none">
          {['Free shipping on orders over €60', 'Standard delivery, estimated within 7–15 business days'].map((t) => (
            <li key={t} className="flex items-start mb-[4px] last:mb-[8px]">
              <RawSvg name="bullet24" />
              <p className="m-0">{t}</p>
            </li>
          ))}
        </ul>
        <p className="m-0 pl-6 typo-15-regular text-semantic-text-tertiary">
          Business days are Monday to Friday, excluding public holidays. Delivery times may vary depending on customs clearance. For more information, please visit our{' '}
          <Link href="/pages/faq" className="text-semantic-text-tertiary no-underline">FAQ</Link>.
        </p>
      </Sheet>
    </>
  )
}

const cartButton =
  'group relative flex items-center justify-center w-full h-[50px] px-[24px] bg-[#1c1c1c] text-white text-[17px] font-semibold leading-[27.2px] tracking-[0.02em] transition-colors duration-200 hover:bg-[#333333] active:bg-black'

function AddToCart() {
  const inline = useRef<HTMLButtonElement>(null)
  const [busy, setBusy] = useState(false)
  const [sticky, setSticky] = useState(false)

  useEffect(() => {
    if (!inline.current) return
    // Root extended far down: the button only stops intersecting above the viewport, so a jump past it is caught too.
    const io = new IntersectionObserver(([e]) => setSticky(!e.isIntersecting), { rootMargin: '0px 0px 100000px 0px' })
    io.observe(inline.current)
    return () => io.disconnect()
  }, [])
  // Room for the bar below the footer.
  useEffect(() => {
    document.body.classList.toggle('max-[750px]:pb-[66px]', sticky)
    return () => document.body.classList.remove('max-[750px]:pb-[66px]')
  }, [sticky])

  // Local state only until the cart API exists.
  const add = () => {
    setBusy(true)
    setTimeout(() => setBusy(false), 600)
  }

  return (
    <>
      <button ref={inline} type="button" className={`${cartButton} mb-[20px]`} aria-busy={busy} onClick={add}>
        <span className="transition-opacity duration-200 group-aria-busy:opacity-0">Add to cart</span>
        <span className="absolute hidden group-aria-busy:flex" aria-hidden="true">
          <RawSvg name="spinner" />
        </span>
      </button>
      <div
        className={`fixed bottom-0 inset-x-0 z-8 px-[16px] pt-[8px] pb-[calc(8px+env(safe-area-inset-bottom,0px))] bg-white shadow-[0_-2px_10px_rgba(0,0,0,0.08)] min-[750px]:hidden ${sticky ? '' : 'invisible pointer-events-none'}`}
        aria-hidden={!sticky}
      >
        <button type="button" className={cartButton} onClick={add}>
          Add to cart
        </button>
      </div>
    </>
  )
}

// Mobile only, as on live.
function Coupon({ coupon }: { coupon: PdpProduct['coupon'] }) {
  const [copied, setCopied] = useState(false)
  const copy = async () => {
    try {
      await navigator.clipboard.writeText(coupon.code)
    } catch {
      return // blocked or unavailable (plain HTTP): do not claim it was copied
    }
    setCopied(true)
    setTimeout(() => setCopied(false), 1500)
  }
  return (
    <div className="-mx-[16px] mb-[20px] flex flex-col items-center gap-4 p-4 bg-[#FAF1F7] md:hidden">
      <div className="flex justify-center items-center gap-2 w-full">
        <span className="shrink-0 typo-15-bold text-semantic-text-primary">Code:</span>
        <button
          type="button"
          className="flex items-center gap-1 rounded-[4px] pl-[9px] pr-[7px] py-[2px] border border-solid border-[#E7C7DE] bg-[rgba(240,217,233,0.7)]"
          aria-label={`Copy coupon code ${coupon.code}`}
          onClick={copy}
        >
          <span className="whitespace-nowrap pt-px typo-14-bold text-semantic-text-primary">{coupon.code}</span>
          <Icon name="copy" size={18} color="#BC6EA4" className={`transition-opacity duration-150 ${copied ? 'opacity-60' : ''}`} />
        </button>
        <span role="status" className="sr-only">{copied ? 'Copied successfully.' : ''}</span>
      </div>
      <div className="flex justify-center w-full max-w-[600px]">
        {coupon.steps.map((s, i) => (
          <Fragment key={i}>
            {i > 0 && <div className="w-px bg-[#F0D9E9] my-0.5 self-stretch"></div>}
            <div className="max-w-[150px] flex-1 flex flex-col items-center gap-[2px] text-center whitespace-nowrap">
              <span className="typo-17-bold text-[#FF5D42]">{s.discount}</span>
              <span className="typo-12-regular text-[#555555]">{s.minimum}</span>
            </div>
          </Fragment>
        ))}
      </div>
      {coupon.caption && <p className="m-0 w-full rounded-[6px] px-4 py-1.5 text-center typo-13-semibold bg-[rgba(240,217,233,0.7)] text-[#AF5E9A]">{coupon.caption}</p>}
    </div>
  )
}

export default function Details({ p, serverNow }: { p: PdpProduct; serverNow: number }) {
  return (
    <div className="flex flex-col">
      <ProductInfo p={p} />
      <Shipment p={p} serverNow={serverNow} />
      <AddToCart />
      <Coupon coupon={p.coupon} />
    </div>
  )
}
