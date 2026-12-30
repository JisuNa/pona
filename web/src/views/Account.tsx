'use client'

import Link from 'next/link'
import { ChevronRightSvg, Logo } from '../components/layout/shared'
import { signOut } from '../data/authActions'
import type { Session } from '../data/session'

const FONT = "[font-family:-apple-system,system-ui,'Segoe_UI',Roboto,Helvetica,Arial,sans-serif] [&_*]:[font-family:inherit]"
const FOCUS = 'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-solid focus-visible:outline-[#121212]'
const MUTED = 'text-[rgba(0,0,0,0.56)]'
const CARD = 'rounded-[16px] bg-white shadow-[0_0_0_0.5px_rgba(0,0,0,0.08),0_2px_12px_rgba(0,0,0,0.08)]'
const OUTLINE = `${FOCUS} flex cursor-pointer items-center rounded-[12px] border-0 bg-transparent text-[14px] leading-[18.9px] font-semibold text-[#121212] shadow-[inset_0_0_0_1px_#dfdfdf] disabled:cursor-default disabled:opacity-40`
const SMALL = `${OUTLINE} h-[34px] px-[12px]`
const HEADING = 'm-0 text-[16px] leading-[19.2px] font-semibold text-black'

const TABS = [
  { tab: 'orders', title: 'Orders' },
  { tab: 'profile', title: 'Profile' },
] as const

type Tab = (typeof TABS)[number]['tab']

// Customer account (live: Shopify-hosted /account/orders and /account/profile): own header, side nav, 640px column.
// Actions without a backend API (edit, addresses, marketing, sign out of all devices) are disabled.
export default function Account({ tab, session }: { tab: Tab; session: Session }) {
  return (
    <div className={`fixed inset-0 flex flex-col overflow-y-auto bg-white text-[14px] leading-[18.9px] tracking-normal text-black ${FONT}`}>
      <div className="mx-auto flex w-full max-w-[1208px] flex-1 flex-col px-[20px]">
        <header className="flex h-[64px] shrink-0 items-center justify-between">
          <Link href="/" aria-label="PONA" className={`${FOCUS} flex items-center text-black`}>
            <Logo className="h-[25px] w-auto" />
            <span className="flex size-[20px]">
              <ChevronRightSvg />
            </span>
          </Link>
          <Link
            href="/account/profile"
            aria-label="Profile"
            className={`${FOCUS} flex size-[32px] items-center justify-center rounded-full bg-[#f6f6f6] text-[15.76px] leading-[21.28px] text-black no-underline`}
          >
            {session.name.charAt(0).toUpperCase()}
          </Link>
        </header>
        <div className="grid flex-1 content-start gap-[24px] pt-[24px] min-[1000px]:grid-cols-[328px_640px] min-[1000px]:gap-0">
          <nav aria-label="Account">
            <ul className="m-0 flex list-none gap-[24px] p-0 min-[1000px]:flex-col min-[1000px]:gap-[6px]">
              {TABS.map((t) => (
                <li key={t.tab}>
                  <Link
                    href={`/account/${t.tab}`}
                    aria-current={t.tab === tab ? 'page' : undefined}
                    className={`${FOCUS} block text-[20px] leading-[24px] font-semibold no-underline ${t.tab === tab ? 'text-black' : MUTED}`}
                  >
                    {t.title}
                  </Link>
                </li>
              ))}
            </ul>
          </nav>
          <main>
            <h1 className="sr-only">{tab === 'orders' ? 'Orders' : 'Profile'}</h1>
            {tab === 'orders' ? <Orders name={session.name} /> : <Profile session={session} />}
          </main>
        </div>
        <footer className="flex shrink-0 items-center py-[20px] text-[12px] leading-[16.2px] text-[#121212]">
          <Link href="/policies" className={`${FOCUS} text-[#121212] underline`}>
            Terms and policies
          </Link>
        </footer>
      </div>
    </div>
  )
}

// Live shows this welcome card when the customer has no orders (there is no order API yet).
function Orders({ name }: { name: string }) {
  return (
    <section className={`${CARD} flex items-center justify-between gap-[16px] p-[32px]`}>
      <div>
        <h2 className="m-0 text-[20px] leading-[24px] font-semibold text-black">Welcome, {name}</h2>
        <p className={`m-0 text-[20px] leading-[24px] font-semibold ${MUTED}`}>Ready to shop?</p>
      </div>
      <Link href="/" className={`${FOCUS} shrink-0 rounded-[12px] bg-[#121212] px-[12px] text-[14px] leading-[34px] font-semibold text-white no-underline`}>
        Shop now
      </Link>
    </section>
  )
}

function Profile({ session }: { session: Session }) {
  return (
    <div className="flex flex-col gap-[24px]">
      <section className="flex flex-col gap-[16px]">
        <div className="flex min-h-[34px] items-center justify-between gap-[16px]">
          <h2 className={HEADING}>{session.name}</h2>
          <button type="button" disabled className={SMALL}>
            Edit
          </button>
        </div>
        <div className={`${CARD} flex justify-between gap-[16px] p-[16px]`}>
          <span className={MUTED}>Email</span>
          <span className="min-w-0 break-all">{session.email}</span>
        </div>
      </section>
      <section className="flex flex-col gap-[16px]">
        <div className="flex min-h-[34px] items-center justify-between gap-[16px]">
          <h2 className={HEADING}>Addresses</h2>
          <button type="button" disabled className={SMALL}>
            Add
          </button>
        </div>
        <div className={`${CARD} flex items-center gap-[20px] p-[16px]`}>
          <span className="flex size-[40px] shrink-0 items-center justify-center rounded-[12px] bg-[#f6f6f6]">
            <svg className="size-[18px]" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden="true">
              <path d="M12 21s-7-6.2-7-11a7 7 0 0 1 14 0c0 4.8-7 11-7 11z" />
              <circle cx="12" cy="10" r="2.5" />
            </svg>
          </span>
          <span className={MUTED}>No addresses added</span>
        </div>
      </section>
      <section className="flex flex-col gap-[16px]">
        <div className="flex min-h-[34px] items-center">
          <h2 className={HEADING}>Marketing preferences</h2>
        </div>
        <div className={`${CARD} flex items-center gap-[10px] p-[16px]`}>
          <svg className={`size-[18px] ${MUTED}`} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.5" aria-hidden="true">
            <rect x="3" y="5" width="18" height="14" rx="2" />
            <path d="m3 7 9 6 9-6" />
          </svg>
          <span className="flex-1">Email</span>
          <button
            type="button"
            role="switch"
            aria-checked="false"
            aria-label="Email marketing"
            disabled
            className="flex h-[24px] w-[40px] items-center rounded-[36px] border border-solid border-[#dedede] bg-white px-[6px] disabled:cursor-default disabled:opacity-40"
          >
            <span className="size-[10px] rounded-full bg-[#5e5e5e]" />
          </button>
        </div>
      </section>
      <div className="mt-[8px] flex items-center gap-[19px]">
        <form action={signOut}>
          <button type="submit" className={`${OUTLINE} h-[39px] px-[16px]`}>
            Sign out
          </button>
        </form>
        <button type="button" disabled className="border-0 bg-transparent p-0 text-[14px] leading-[18.9px] text-[#121212] disabled:cursor-default disabled:opacity-40">
          Sign out of all devices
        </button>
      </div>
    </div>
  )
}
