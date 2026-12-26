'use client'

import Link from 'next/link'
import CartDrawer from './CartDrawer'
import GnbDesktop from './GnbDesktop'
import HeaderDrawer from './HeaderDrawer'
import { SearchButton } from './SearchModal'
import { AccountSvg, Logo } from './shared'
import type { Category } from '../../data/navigation'

type Props = {
  drawerOpen: boolean
  setDrawerOpen: (v: boolean) => void
  cartOpen: boolean
  setCartOpen: (v: boolean) => void
  onSearch: () => void
  categories: Category[]
}

// Account icon: the popover trigger shows from 768px, the drawer trigger below it (both link to /account, which sends signed-out visitors to login).
const AccountLink = ({ className }: { className: string }) => (
  <Link href="/account" className={`size-10 text-[rgba(0,0,0,0.81)] ${className}`} aria-label="Account">
    <span className="flex size-10 items-center justify-center">
      <AccountSvg />
    </span>
  </Link>
)

// header_section: always-fixed header row + desktop category row.
export default function Header({ drawerOpen, setDrawerOpen, cartOpen, setCartOpen, onSearch, categories }: Props) {
  return (
    <header className="fixed inset-x-0 top-[var(--announcement-bar-height)] z-8 bg-white text-[rgba(0,0,0,0.81)]">
      <div
        className="relative mx-auto max-w-[var(--max-desktop-page-width)] after:absolute after:bottom-0 after:left-[calc(50%-50vw)] after:h-px after:w-screen after:bg-semantic-divider-thin after:content-['']"
      >
        <h1 className="sr-only">Pona | Authentic K-beauty</h1>
        <div className="relative bg-white">
          <div className="relative grid h-[var(--header-height)] grid-cols-[44px_auto_1fr_auto] items-center px-[6px]">
            <div className="w-11">
              <HeaderDrawer open={drawerOpen} setOpen={setDrawerOpen} onSearch={onSearch} categories={categories} />
            </div>
            <Link href="/" className="text-black lg:absolute lg:inset-x-0 lg:mx-auto lg:w-fit" aria-label="PONA">
              <Logo className="h-5 w-auto lg:h-9" />
            </Link>
            <div className="col-start-4 flex items-center justify-self-end">
              <SearchButton onClick={onSearch} />
              <AccountLink className="max-md:hidden" />
              <AccountLink className="md:hidden" />
              <CartDrawer open={cartOpen} setOpen={setCartOpen} />
            </div>
          </div>
        </div>
        <GnbDesktop categories={categories} />
      </div>
    </header>
  )
}
