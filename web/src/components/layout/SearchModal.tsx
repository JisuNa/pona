'use client'

import { useEffect, useRef } from 'react'
import { useRouter } from 'next/navigation'
import { ChevronLeftSvg, Icon, SearchSvg, useModal } from './shared'

export function SearchButton({ onClick, className = 'text-[rgba(0,0,0,0.81)]', iconSize = 28 }: { onClick: () => void; className?: string; iconSize?: number }) {
  return (
    <button onClick={onClick} className={`flex size-10 min-w-10 items-center justify-center ${className}`} aria-label="Search" aria-haspopup="dialog">
      <Icon size={iconSize}>
        <SearchSvg />
      </Icon>
    </button>
  )
}

// Static initial state of the predictive search dialog: the results list is filled by JS only after typing.
// Below 768px it is a full-screen sheet; from 768px a panel under the header group with a dimmed backdrop below it.
export default function SearchModal({ open, onClose }: { open: boolean; onClose: () => void }) {
  const ref = useRef<HTMLDialogElement>(null)
  const inputRef = useRef<HTMLInputElement>(null)
  const router = useRouter()
  useModal(ref, open)
  // showModal() focuses the first button (the mobile back button); live focuses the input.
  useEffect(() => {
    if (open) inputRef.current?.focus()
  }, [open])
  return (
    <dialog
      ref={ref}
      onClose={onClose}
      onClick={(e) => e.target === e.currentTarget && onClose()}
      className="fixed inset-0 m-0 h-full max-h-full w-full max-w-full flex-col overflow-hidden border-0 bg-white p-0 open:flex max-md:open:animate-[pona-slide-in-bottom_0.3s_cubic-bezier(0.32,0.72,0,1)] max-md:backdrop:hidden md:top-[var(--header-group-height)] md:h-fit md:max-h-[calc(80dvh-var(--header-group-height,88px))] md:open:animate-[pona-slide-in-top_0.3s_cubic-bezier(0.32,0.72,0,1)] md:backdrop:bg-[rgba(0,0,0,0.15)] md:backdrop:[clip-path:inset(var(--header-group-height,88px)_0_0_0)] md:open:backdrop:animate-[pona-backdrop-dim_0.125s_ease-in-out_forwards]"
      aria-labelledby="search-modal-heading"
    >
      <h2 id="search-modal-heading" className="sr-only">
        Search
      </h2>
      <div className="relative z-4 mx-auto flex w-full items-center bg-white max-md:min-h-0 max-md:flex-auto max-md:items-stretch" role="search" aria-label="Search">
        <form
          action="/search"
          method="get"
          role="search"
          className="relative mx-auto w-full max-w-[1024px] self-start max-md:flex max-md:min-h-0 max-md:flex-col max-md:self-stretch"
          onSubmit={(e) => {
            e.preventDefault()
            const q = String(new FormData(e.currentTarget).get('q')).trim()
            if (!q) return
            router.push(`/search?q=${encodeURIComponent(q)}`)
            onClose() // Layout only closes overlays on URL change; resubmitting the current query must close too.
          }}
        >
          <div className="z-20 shrink-0 md:sticky md:top-0 md:px-4 md:pt-4 md:pb-1">
            <div className="relative z-4 flex w-full items-center bg-white px-2 max-md:h-[50px] max-md:[border-bottom:1px_solid_rgba(0,0,0,0.06)] md:h-12 md:border md:border-semantic-border-strong md:pr-10 md:pl-[42px]">
              <button type="button" className="flex size-10 shrink-0 items-center justify-center bg-white p-[6px] text-[rgba(0,0,0,0.81)] md:hidden" aria-label="Close dialog" onClick={onClose}>
                <Icon size={24} iconColor="var(--color-semantic-icon-primary)">
                  <ChevronLeftSvg />
                </Icon>
              </button>
              <div className="flex w-full items-center justify-between bg-white text-[14px] text-semantic-text-strong max-md:h-10 max-md:rounded-[4px]">
                <label htmlFor="cmdk-input" className="sr-only">
                  Search
                </label>
                <input
                  ref={inputRef}
                  className="typo-14-medium h-[19px] w-full appearance-none overflow-hidden text-ellipsis rounded-[4px] border-0 bg-transparent text-semantic-text-primary caret-semantic-accent-coral-primary outline-none placeholder:text-[#8a8a8a] [&::-webkit-search-cancel-button]:hidden"
                  id="cmdk-input"
                  type="search"
                  name="q"
                  role="combobox"
                  aria-expanded="false"
                  aria-controls="predictive-search-results"
                  aria-haspopup="listbox"
                  aria-autocomplete="list"
                  autoComplete="off"
                  placeholder="Search for products, brands..."
                />
                <button
                  type="submit"
                  className="order-1 flex min-h-10 min-w-10 shrink-0 cursor-default items-center justify-center bg-white p-[6px] text-black md:absolute md:top-1/2 md:left-3 md:min-h-6 md:min-w-6 md:-translate-y-[50%] md:p-0"
                  aria-label="Search"
                >
                  <span className="flex size-7 items-center justify-center text-semantic-icon-primary md:size-6 [&>svg]:size-full" aria-hidden="true">
                    <SearchSvg />
                  </span>
                </button>
              </div>
            </div>
            <div className="h-px bg-[rgba(0,0,0,0.81)] md:hidden"></div>
          </div>
          <div className="relative z-2 flex w-full flex-col overflow-hidden max-md:min-h-0 max-md:flex-auto md:h-fit md:max-h-[calc(80dvh-var(--header-group-height,88px)-68px)] md:rounded-b-[14px]">
            <div
              className="overflow-y-auto bg-white [scrollbar-width:none] max-md:min-h-0 max-md:flex-auto md:max-h-[calc(80dvh-var(--header-group-height,88px)-68px)] [&::-webkit-scrollbar]:hidden"
              tabIndex={-1}
            >
              <div id="predictive-search-results" role="listbox"></div>
            </div>
          </div>
        </form>
      </div>
    </dialog>
  )
}
