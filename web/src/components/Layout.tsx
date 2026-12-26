'use client'

import { Suspense, useEffect, useRef, useState, type ReactNode } from 'react'
import { usePathname, useRouter, useSearchParams } from 'next/navigation'
import AnnouncementBar, { type AnnouncementVariant } from './layout/AnnouncementBar'
import Footer from './layout/Footer'
import Header from './layout/Header'
import SearchModal from './layout/SearchModal'
import { useScrollLock } from './layout/shared'
import { clearBackNav, isBackNav } from './backNav'
import type { Category } from '../data/navigation'
import './layout/layout.css'

// useSearchParams needs its own Suspense boundary, so the URL watcher is a separate leaf component.
// Like live, ?is_cart_modal=true opens the cart drawer and is then rewritten to false.
function UrlChange({ onChange, onCartModal }: { onChange: () => void; onCartModal: () => void }) {
  const pathname = usePathname()
  const params = useSearchParams().toString()
  const router = useRouter()
  const rewriting = useRef(false)
  useEffect(() => {
    const next = new URLSearchParams(params)
    if (next.get('is_cart_modal') === 'true') {
      onCartModal()
      rewriting.current = true // the rewrite below is a URL change too, and must not close the drawer
      next.set('is_cart_modal', 'false')
      router.replace(`${pathname}?${next}`, { scroll: false })
    } else if (rewriting.current) rewriting.current = false
    else onChange()
  }, [pathname, params]) // eslint-disable-line react-hooks/exhaustive-deps -- only URL changes may close overlays
  return null
}

// categories: categories of the hamburger drawer and the desktop nav, fetched by the server layout (data/categories.ts).
export default function Layout({ children, announcement, categories }: { children: ReactNode; announcement?: AnnouncementVariant; categories: Category[] }) {
  const [drawerOpen, setDrawerOpen] = useState(false)
  const [cartOpen, setCartOpen] = useState(false)
  const [searchOpen, setSearchOpen] = useState(false)
  const pathname = usePathname()

  useScrollLock(drawerOpen)

  // Original links are full page loads, which start at the top; back/forward keeps the position the page restores.
  useEffect(() => {
    if (!isBackNav(pathname)) window.scrollTo(0, 0)
    clearBackNav()
  }, [pathname])

  // Original links are full page loads, so any navigation closes open overlays.
  const closeOverlays = () => {
    setDrawerOpen(false)
    setCartOpen(false)
    setSearchOpen(false)
  }

  return (
    <>
      {/* Header group: announcement bar and header are fixed; the divider stays in flow under them. */}
      <div id="header-group" className="contents">
        <AnnouncementBar variant={announcement} />
        <Header drawerOpen={drawerOpen} setDrawerOpen={setDrawerOpen} cartOpen={cartOpen} setCartOpen={setCartOpen} onSearch={() => setSearchOpen(true)} categories={categories} />
        <div className="h-px shrink-0 bg-[rgba(0,0,0,0.06)]"></div>
      </div>
      <main id="MainContent" className="mx-auto flex w-full max-w-[var(--max-desktop-page-width)] flex-1 flex-col px-[var(--page-x-padding)]" role="main">
        {children}
      </main>
      <Footer />
      <SearchModal open={searchOpen} onClose={() => setSearchOpen(false)} />
      <Suspense>
        <UrlChange onChange={closeOverlays} onCartModal={() => setCartOpen(true)} />
      </Suspense>
    </>
  )
}
