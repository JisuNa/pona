'use client'

import { useEffect, useRef, useState } from 'react'
import Link from 'next/link'
import { cartCoupon } from '../../data/navigation'
import { CartSvg, CloseSvg, Icon, useModal } from './shared'

// Cart icon + drawer in its empty state (no cart API).
export default function CartDrawer({ open, setOpen }: { open: boolean; setOpen: (v: boolean) => void }) {
  const ref = useRef<HTMLDialogElement>(null)
  const [copied, setCopied] = useState(false)
  useModal(ref, open)
  const close = () => setOpen(false)

  const toast = useRef<number>(undefined)
  useEffect(() => () => clearTimeout(toast.current), [])

  const copy = () =>
    navigator.clipboard?.writeText(cartCoupon.code).then(() => {
      setCopied(true)
      clearTimeout(toast.current)
      toast.current = window.setTimeout(() => setCopied(false), 2000)
    })

  return (
    <div>
      <button className="flex size-10 justify-center text-[rgba(0,0,0,0.81)]" onClick={() => setOpen(true)} aria-haspopup="dialog" aria-label="Cart" aria-describedby="cart-bubble-text">
        <span className="relative flex size-10 items-center justify-center" aria-hidden="true">
          <Icon size={28}>
            <CartSvg />
          </Icon>
        </span>
        <span id="cart-bubble-text" className="sr-only" role="status">
          Total items in cart: 0
        </span>
      </button>
      <dialog
        ref={ref}
        onClose={close}
        onClick={(e) => e.target === e.currentTarget && close()}
        className="fixed inset-0 m-0 ml-auto h-full max-h-dvh w-[25rem] max-w-[95vw] min-w-screen overflow-hidden border-0 bg-white p-0 shadow-[0_4px_20px_rgba(0,0,0,0.15)] open:animate-[pona-slide-in-right_0.125s_ease-in-out] backdrop:bg-[rgba(0,0,0,0.15)] open:backdrop:animate-[pona-backdrop-dim_0.125s_ease-in-out_forwards] md:min-w-[390px]"
        aria-labelledby="cart-drawer-heading"
      >
        <div className="flex h-dvh flex-col items-center justify-center overflow-hidden">
          <div className="flex h-full w-full flex-col">
            <div className="flex min-h-9 items-center justify-center gap-[10px] bg-[#F0D9E9] px-4">
              <span className="typo-13-medium text-semantic-text-primary">{cartCoupon.text}</span>
              <button type="button" onClick={copy}>
                <p className="typo-13-bold text-semantic-text-primary underline">
                  Code : <span>{cartCoupon.code}</span>
                </p>
              </button>
            </div>
            <div
              className={`pointer-events-none absolute inset-x-4 bottom-6 z-9999 flex h-[46px] items-center justify-center whitespace-pre-wrap rounded-[6px] bg-[rgba(0,0,0,0.6)] px-4 text-center text-[14px] leading-[1.6] text-white transition-[opacity,visibility] duration-300 ease-[ease] ${copied ? 'visible opacity-100' : 'invisible opacity-0'}`}
              aria-live="polite"
            >
              Copied successfully.
            </div>
            <div className="sticky top-0 z-[1] flex h-[52px] w-full items-center justify-center bg-white px-4 [border-bottom:1px_solid_var(--color-semantic-divider)]">
              <h2 className="typo-18-bold flex items-center gap-2 text-center text-[rgba(0,0,0,0.81)]" id="cart-drawer-heading">
                My Cart
              </h2>
              <button onClick={close} className="absolute top-1/2 right-2 z-[1] flex size-10 -translate-y-[50%] items-center justify-center rounded-full text-[rgba(0,0,0,0.81)] hover:opacity-80" aria-label="Close dialog">
                <Icon size={24}>
                  <CloseSvg />
                </Icon>
              </button>
            </div>
            <div className="flex flex-auto flex-col justify-center overflow-y-auto bg-white text-center" aria-label="Cart">
              <div className="flex flex-col overflow-y-auto px-4">
                <div className="flex flex-col items-center justify-center">
                  <div className="h-[225px]"></div>
                  <p className="typo-18-semibold text-semantic-text-primary">Your cart is empty.</p>
                  <Link className="typo-16-bold mt-6 flex h-[50px] max-h-[50px] items-center bg-black px-5 py-4 text-semantic-text-strong-inverse" href="/collections/all" onClick={close}>
                    Start Shopping
                  </Link>
                </div>
              </div>
            </div>
          </div>
        </div>
      </dialog>
    </div>
  )
}
