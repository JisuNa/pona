'use client'

import { useEffect, useRef, useState } from 'react'
import Link from 'next/link'
import { Icon } from './icons'

type Props = { title: string; menu: [string, string][]; tabs: (string | [string, string])[]; active: string; onTab?: (tab: string) => void }

// A linked tab opens a new page, so the strip has to scroll to the active one itself.
const centerTab = (tab: HTMLElement | null) => {
  const strip = tab?.parentElement
  if (strip) strip.scrollLeft = tab.offsetLeft - (strip.clientWidth - tab.offsetWidth) / 2
}
const tabClass = (active: boolean) =>
  `relative inline-flex shrink-0 cursor-pointer items-center px-1 py-2 text-[14px] leading-none text-[rgba(0,0,0,0.81)] transition-opacity duration-200 focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-black ${active ? 'font-bold after:absolute after:-bottom-1 after:left-0 after:h-[2px] after:w-full after:bg-semantic-border-strong' : 'font-medium opacity-40 hover:opacity-70'}`

// category-tab-header section: title dropdown (popover from 1024px, bottom sheet below) + category tabs: a plain label calls onTab, a [label, href] pair is a link. Sticky from 1025px.
export default function CategoryHeader({ title, menu, tabs, active, onTab }: Props) {
  const [open, setOpen] = useState(false)
  const root = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!open) return
    const close = (e: MouseEvent) => !root.current!.contains(e.target as Node) && setOpen(false)
    const esc = (e: KeyboardEvent) => e.key === 'Escape' && setOpen(false)
    document.addEventListener('click', close)
    document.addEventListener('keydown', esc)
    return () => {
      document.removeEventListener('click', close)
      document.removeEventListener('keydown', esc)
    }
  }, [open])

  return (
    <div className="relative z-[2] -mx-4 bg-white px-4 pt-3 min-[1025px]:sticky min-[1025px]:top-[calc(var(--header-height,0px)+var(--announcement-bar-height,0px)+var(--desktop-header-menus-height,0px))]">
      <div className="relative after:absolute after:bottom-0 after:left-0 after:h-px after:w-full after:bg-semantic-divider-thin">
        <div ref={root} className="relative flex h-11 items-center">
          <button type="button" className="inline-flex cursor-pointer items-center gap-2 lg:gap-3 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-black" aria-haspopup="true" aria-expanded={open} onClick={() => setOpen(!open)}>
            <span className="typo-18-bold text-semantic-text-primary">{title}</span>
            <span className={`flex h-6 w-6 items-center justify-center rounded-full border border-solid border-semantic-border-secondary ${open ? 'lg:rotate-[180deg]' : ''}`}>
              <Icon name="caret" size={12} color="var(--color-palette-gray-800)" />
            </span>
          </button>
          <div className={`absolute top-[calc(50%+21px)] left-0 z-[999] hidden max-h-[300px] min-w-[280px] overflow-y-auto rounded-lg bg-white shadow-[0_4px_24px_rgba(0,0,0,0.12)] ${open ? 'lg:block' : ''}`}>
            {menu.map(([label, href]) => (
              <Link
                key={href}
                href={href}
                aria-current={label === title ? 'page' : undefined}
                onClick={() => setOpen(false)}
                className={`flex h-12 w-full items-center justify-between border-0 border-solid border-semantic-divider-thin px-4 py-3 text-[14px] leading-[1.6] text-[rgba(0,0,0,0.81)] no-underline transition-colors duration-150 not-first:border-t hover:bg-[#f5f5f5] focus-visible:bg-[#f5f5f5] ${label === title ? 'font-medium' : ''}`}
              >
                <span>{label}</span>
                {label === title && <Icon name="checkmark" size={24} />}
              </Link>
            ))}
          </div>
          <div className={`fixed inset-0 z-[1000] bg-[rgba(0,0,0,0.4)] transition-[opacity,visibility] duration-300 lg:hidden ${open ? 'visible opacity-100' : 'invisible opacity-0'}`} onClick={() => setOpen(false)}></div>
          <div className={`fixed inset-x-0 bottom-0 z-[1001] max-h-[70vh] overflow-y-auto rounded-t-[12px] bg-white transition-[translate,visibility] duration-300 lg:hidden ${open ? 'visible translate-y-0' : 'invisible translate-y-[100%]'}`}>
            <div className="pt-6 pb-[calc(16px+env(safe-area-inset-bottom,0px))]">
              {menu.map(([label, href]) => (
                <Link
                  key={href}
                  href={href}
                  aria-current={label === title ? 'page' : undefined}
                  onClick={() => setOpen(false)}
                  className="relative flex h-14 w-full items-center justify-between px-5 py-4 no-underline before:absolute before:top-0 before:left-4 before:h-px before:w-[calc(100%-32px)] before:bg-semantic-divider-thin first:before:hidden active:bg-[#f5f5f5] focus-visible:bg-[#f5f5f5]"
                >
                  <span className="typo-16-semibold text-semantic-text-strong">{label}</span>
                  {label === title && <Icon name="checkmark" size={24} className="text-[rgba(0,0,0,0.81)]" />}
                </Link>
              ))}
            </div>
          </div>
        </div>
        <div className="-mx-4 flex gap-3 overflow-x-auto px-4 py-1 [scrollbar-width:none]">
          {tabs.map((t) =>
            typeof t === 'string' ? (
              <button key={t} type="button" aria-pressed={t === active} onClick={() => onTab?.(t)} className={tabClass(t === active)}>
                {t}
              </button>
            ) : (
              <Link key={t[1]} href={t[1]} ref={t[0] === active ? centerTab : undefined} aria-current={t[0] === active ? 'page' : undefined} className={`no-underline ${tabClass(t[0] === active)}`}>
                {t[0]}
              </Link>
            ),
          )}
        </div>
      </div>
    </div>
  )
}
