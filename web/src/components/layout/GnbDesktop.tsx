'use client'

import { useEffect, useRef, useState, type MouseEvent } from 'react'
import { blog, drawerSections, membership, type Category, type NavItem } from '../../data/navigation'
import { ChevronLeftSvg, ChevronRightSvg, Icon, NavLink } from './shared'

// Hover: bold + underline; the hidden bold ::before copy (data-text) reserves the bold width so the row never shifts.
const hoverText =
  'underline-offset-[0.125em] decoration-[length:0.075em] hover:font-bold! hover:underline hover:decoration-current before:pointer-events-none before:invisible before:h-0 before:overflow-hidden before:font-bold before:content-[attr(data-text)]'
const linkClass = (color: string) => `flex h-full flex-col items-center justify-center px-4 typo-16-medium ${color} ${hoverText}`
const itemClass = 'relative flex h-full items-center'
const plainItems: NavItem[] = drawerSections.flatMap((s) => s.items)

// Desktop (>=1024px) category row: gnb-menus-desktop-component with hover submenus and scroll arrows.
export default function GnbDesktop({ categories }: { categories: Category[] }) {
  const trackRef = useRef<HTMLDivElement>(null)
  const hideTimer = useRef(0)
  const [menu, setMenu] = useState<{ handle: string; top: number; left: number; shown: boolean } | null>(null)
  const [nav, setNav] = useState({ prev: false, next: false })

  const updateNav = () => {
    const t = trackRef.current
    if (!t) return // ResizeObserver reports once more as the header unmounts (leaving the store layout)
    const scrollable = t.scrollWidth - t.clientWidth > 1
    setNav({ prev: scrollable && t.scrollLeft > 0, next: scrollable && t.scrollLeft + t.clientWidth < t.scrollWidth - 1 })
  }
  useEffect(() => {
    const ro = new ResizeObserver(updateNav)
    ro.observe(trackRef.current!)
    return () => ro.disconnect()
  }, [])

  // Submenu is position:fixed under the hovered item (the track scrolls horizontally, so it cannot be absolute).
  const show = (handle: string, e: MouseEvent<HTMLDivElement>) => {
    clearTimeout(hideTimer.current)
    const rect = e.currentTarget.getBoundingClientRect()
    setMenu({ handle, top: rect.bottom, left: rect.left, shown: true })
  }
  const hide = () => {
    hideTimer.current = window.setTimeout(() => setMenu((m) => m && { ...m, shown: false }), 100)
  }
  const scroll = (dir: 1 | -1) => trackRef.current!.scrollBy({ left: dir * trackRef.current!.clientWidth * 0.8, behavior: 'smooth' })

  const plain = (it: NavItem) => (
    <div key={it.title} className={itemClass}>
      <NavLink href={it.href} className={linkClass('text-semantic-text-primary')} data-text={it.title}>
        <span className="flex items-center gap-1.5 whitespace-nowrap">
          <span>{it.title}</span>
        </span>
      </NavLink>
    </div>
  )

  return (
    <div className="relative hidden lg:block">
      <div ref={trackRef} onScroll={updateNav} className="flex h-14 items-center justify-center-safe gap-5 overflow-x-auto scroll-smooth [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
        <div className={itemClass}>
          <NavLink href={membership.href} className={linkClass('text-semantic-accent-coral-primary')} data-text={membership.title}>
            <span>{membership.title}</span>
          </NavLink>
        </div>
        {plainItems.map((it) => plain(it))}
        {categories.map((c) => {
          const m = menu?.handle === c.handle ? menu : null
          return (
            <div key={c.handle} className={itemClass} onMouseEnter={(e) => show(c.handle, e)} onMouseLeave={hide}>
              <NavLink href={c.href} className={linkClass('text-semantic-text-primary')} data-text={c.title}>
                <span className="flex items-center gap-1.5 whitespace-nowrap">
                  <span>{c.title}</span>
                </span>
              </NavLink>
              <div
                className={`fixed z-100 flex w-fit flex-col justify-center bg-white pt-[7px] shadow-[0_4px_12px_rgba(0,0,0,0.06)] transition-opacity duration-100 ${m?.shown ? 'pointer-events-auto opacity-100' : 'pointer-events-none opacity-0'}`}
                style={m ? { top: m.top, left: m.left } : undefined}
              >
                {c.groups[0].items.map((s) => (
                  <NavLink
                    key={s.title}
                    href={s.href}
                    data-text={s.title}
                    className={`flex h-11 flex-col justify-center whitespace-nowrap px-4 typo-14-medium text-semantic-text-primary ${hoverText}`}
                  >
                    {s.title}
                  </NavLink>
                ))}
                <div className="absolute left-[calc(-80vw-50%)] z-[-1] h-[calc(100%+20px)] w-[calc(100%+150vw)] bg-white"></div>
              </div>
            </div>
          )
        })}
        {plain(blog)}
      </div>
      {(['prev', 'next'] as const).map((dir) => (
        <div
          key={dir}
          className={`absolute top-1/2 z-3 flex h-14 w-16 -translate-y-[50%] items-center justify-center transition-opacity duration-300 ease-[ease] ${dir === 'prev' ? 'left-0 bg-linear-[90deg,#fff,rgba(255,255,255,0.7),rgba(255,255,255,0)]' : 'right-0 bg-linear-[270deg,#fff,rgba(255,255,255,0.7),rgba(255,255,255,0)]'}${nav[dir] ? '' : ' pointer-events-none opacity-0'}`}
        >
          <button
            className="flex size-[34px] items-center justify-center rounded-[10px] border border-semantic-border-secondary bg-semantic-background-elevated p-0 shadow-[0_2px_6px_rgba(0,0,0,0.05)]"
            type="button"
            aria-label={dir === 'prev' ? 'Previous' : 'Next'}
            onClick={() => scroll(dir === 'prev' ? -1 : 1)}
          >
            <Icon size={24} iconColor="var(--color-semantic-icon-teritary)">
              {dir === 'prev' ? <ChevronLeftSvg /> : <ChevronRightSvg />}
            </Icon>
          </button>
        </div>
      ))}
    </div>
  )
}
