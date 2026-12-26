'use client'

import { useState, type ReactNode } from 'react'
import { brandLinks, type Category, type NavItem } from '../../data/navigation'
import { ChevronLeftSvg, ChevronRightSvg, CloseSvg, Icon, Logo, NavLink } from './shared'
import { SearchButton } from './SearchModal'

// Row with an inset hairline under it (theme's .gnb-menu::after).
const divided = "relative after:absolute after:-bottom-px after:left-4 after:h-px after:w-[calc(100%-32px)] after:bg-semantic-divider-thin after:content-['']"
const rowBase = 'flex h-14 items-center justify-between py-4 pr-5'
const row = `${rowBase} pl-4`
const iconButton = 'flex size-10 shrink-0 items-center justify-center p-0'

const Chevron = () => (
  <Icon size={20} className="shrink-0 text-semantic-icon-strong">
    <ChevronRightSvg />
  </Icon>
)

const Label = ({ children }: { children: ReactNode }) => <li className="typo-13-medium flex h-7 items-center pl-4 text-semantic-text-tertiary">{children}</li>
const Spacer = ({ h = 28 }: { h?: number }) => <li className="block" style={{ height: h }}></li>

function DrawerLink({ item }: { item: NavItem }) {
  return (
    <li className={`mb-px ${divided}`}>
      <NavLink href={item.href} className={row}>
        <div className="flex items-center">
          <span className="typo-16-semibold text-semantic-text-strong">{item.title}</span>
        </div>
        <div className="flex items-center">
          <Chevron />
        </div>
      </NavLink>
    </li>
  )
}

// Hamburger drawer (header-drawer snippet, "mobile" category slot). Shown at every width.
// categories: from GET /categories (data/categories.ts).
export default function HeaderDrawer({ open, setOpen, onSearch, categories }: { open: boolean; setOpen: (v: boolean) => void; onSearch: () => void; categories: Category[] }) {
  const [panel, setPanel] = useState<string | null>(null)
  const close = () => {
    setOpen(false)
    setPanel(null)
  }

  return (
    <>
      <button
        type="button"
        className="flex size-10 items-center p-1.5"
        aria-label="Menu"
        aria-expanded={open}
        onClick={() => {
          close()
          if (!open) setOpen(true)
        }}
      >
        <svg xmlns="http://www.w3.org/2000/svg" width="28" height="28" viewBox="0 0 28 28" fill="none">
          <path d="M21.875 8.53125H6.125V7.21875H21.875V8.53125Z" fill="#121212" />
          <path d="M21.875 14.6562H6.125V13.3438H21.875V14.6562Z" fill="#121212" />
          <path d="M6.125 20.7812H21.875V19.4688H6.125V20.7812Z" fill="#121212" />
        </svg>
      </button>
      <div
        className={`fixed top-0 left-0 z-100 flex h-dvh w-[calc(100%-48px)] max-w-[400px] flex-col overflow-hidden bg-white text-[14px] leading-[1.6] transition-all duration-300 ease-in-out ${open ? 'visible translate-x-[0px] opacity-100' : 'invisible -translate-x-[100%] opacity-0'}`}
      >
        <div className="flex h-[52px] shrink-0 items-center justify-between pr-3 pl-4">
          <Logo className="h-[22px] w-auto text-black" />
          <div className="flex items-center">
            <SearchButton onClick={onSearch} iconSize={24} className="text-semantic-icon-strong transition-opacity duration-200 hover:opacity-60" />
            <button className={`${iconButton} transition-opacity duration-200 hover:opacity-60`} type="button" aria-label="Close" onClick={close}>
              <Icon size={24} className="text-semantic-icon-strong">
                <CloseSvg />
              </Icon>
            </button>
          </div>
        </div>
        <nav className="flex-1 overflow-y-auto">
          <div className="h-3"></div>
          <ul className="m-0 list-none p-0" role="list">
            {/* The drawer keeps only Brands and Categories; the desktop nav row still lists every section. */}
            <Label>Brands</Label>
            {brandLinks.map((b) => (
              <DrawerLink key={b.title} item={b} />
            ))}
            <Spacer />
            <Label>Categories</Label>
            {categories.map((c) => (
              <li key={c.handle} className={`mb-px ${divided}`}>
                <button type="button" onClick={() => setPanel(c.handle)} className={`${row} w-full text-left`} aria-haspopup="true">
                  <span className="typo-16-semibold text-semantic-text-strong">{c.title}</span>
                  <Chevron />
                </button>
                {/* fixed inside the drawer: its translate (also 0px when open) makes it the containing block, so the panel covers the drawer only */}
                <div
                  aria-hidden={panel !== c.handle}
                  className={`fixed inset-0 z-101 flex flex-col bg-white transition-transform duration-300 ease-in-out motion-reduce:transition-none ${panel === c.handle ? 'translate-x-0' : 'translate-x-[100%]'}`}
                >
                  <div className="flex h-[52px] shrink-0 items-center justify-between pr-3 pl-[6px] [border-bottom:1px_solid_var(--color-semantic-divider-thin)]">
                    <div className="flex min-w-0 items-center">
                      <button type="button" onClick={() => setPanel(null)} aria-label="Previous" className={iconButton}>
                        <Icon size={28} className="text-semantic-icon-strong">
                          <ChevronLeftSvg />
                        </Icon>
                      </button>
                      <span className="typo-18-bold truncate pl-1 text-semantic-text-primary">{c.title}</span>
                    </div>
                    <button type="button" onClick={close} aria-label="Close" className={iconButton}>
                      <Icon size={28} className="text-semantic-icon-strong">
                        <CloseSvg />
                      </Icon>
                    </button>
                  </div>
                  <nav className="flex-1 overflow-y-auto pb-[60px]">
                    <ul className="m-0 list-none p-0" role="list">
                      <li className={`mb-px ${divided}`}>
                        <NavLink href={c.href} className={`${row} typo-16-semibold text-semantic-text-strong`}>
                          <span>All</span>
                          <Chevron />
                        </NavLink>
                      </li>
                      {c.groups.map((g, gi) => (
                        <SubGroup key={gi} label={g.label} items={g.items} indent={c.handle === 'skin_care'} />
                      ))}
                    </ul>
                  </nav>
                </div>
              </li>
            ))}
            <Spacer h={60} />
          </ul>
        </nav>
      </div>
      <div className={`fixed inset-0 z-99 bg-[rgba(0,0,0,0.4)] transition-all duration-300 ease-in-out ${open ? 'visible opacity-100' : 'invisible opacity-0'}`} onClick={close}></div>
    </>
  )
}

// Face Care's sub links are indented and regular weight under their group labels.
function SubGroup({ label, items, indent }: { label?: string; items: NavItem[]; indent: boolean }) {
  return (
    <>
      {label && <li className={`typo-16-semibold flex h-14 items-center px-4 text-semantic-text-strong ${divided}`}>{label}</li>}
      {items.map((it) => (
        <li key={it.title} className={`mb-px ${divided}`}>
          <NavLink href={it.href} className={`${rowBase} typo-16-semibold text-semantic-text-strong ${indent ? 'pl-9 font-normal!' : 'pl-4'}`}>
            <span>{it.title}</span>
            <Chevron />
          </NavLink>
        </li>
      ))}
    </>
  )
}
