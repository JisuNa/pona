'use client'

import { useState } from 'react'
import Link from 'next/link'
import { useRouter } from 'next/navigation'
import { Logo } from '../components/layout/shared'

const FONT = "[font-family:-apple-system,system-ui,'Segoe_UI',Roboto,Helvetica,Arial,sans-serif] [&_*]:[font-family:inherit]"
const FOCUS = 'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-solid focus-visible:outline-[#121212]'
const SOCIAL = `${FOCUS} flex h-[49px] flex-1 cursor-pointer items-center justify-center rounded-[12px] border border-solid border-[#dedede] bg-white`
const FIELD = 'flex h-[49px] items-center rounded-[12px] border border-solid border-[#dedede] bg-white focus-within:border-[#121212]'
const INPUT = 'h-full min-w-0 flex-1 rounded-[12px] border-0 bg-transparent px-[10px] text-[14px] leading-[18.9px] text-black outline-none placeholder:text-[#707070] focus:shadow-none'
const SUBMIT = `${FOCUS} mr-[6px] flex h-[35px] w-[34px] cursor-pointer items-center justify-center rounded-[8px] bg-white text-black disabled:cursor-default disabled:opacity-40`

const Arrow = () => (
  <svg className="size-[14px]" viewBox="0 0 14 14" fill="none" stroke="currentColor" strokeWidth="1.4" aria-hidden="true">
    <path strokeLinecap="round" strokeLinejoin="round" d="M1.5 7h11m0 0-3.826 4.75M12.5 7 8.674 2.25" />
  </svg>
)

// Live Shopify-hosted sign-in page (email, then a 6-digit one-time code). Local state only: no API, nothing is sent.
// Fixed to the viewport, so the body padding reserved for the store header doesn't apply.
export default function Login() {
  const router = useRouter()
  const [email, setEmail] = useState('')
  const [step, setStep] = useState<'email' | 'code'>('email')
  const [code, setCode] = useState('')

  return (
    <div className={`fixed inset-0 flex flex-col overflow-y-auto bg-white px-[20px] text-[14px] leading-[18.9px] tracking-normal text-black ${FONT}`}>
      <header className="flex shrink-0 justify-center pt-[40px] pb-[20px]">
        <Link href="/" aria-label="PIYONNA" className={FOCUS}>
          <Logo className="block h-[27px] w-[100px]" />
        </Link>
      </header>
      <main className="mx-auto flex w-full max-w-[379px] flex-1 flex-col justify-center">
        <h1 className="m-0 text-[22px] leading-[26.4px] font-semibold tracking-normal text-black">{step === 'email' ? 'Sign in' : 'Enter code'}</h1>
        <p className="m-0 mt-[6px] text-[rgba(0,0,0,0.56)]">{step === 'email' ? 'Sign in or create an account' : `Sent to ${email}`}</p>
        {step === 'email' ? (
          <>
            {/* The light ring is live's focus state: the button has focus when the page opens. */}
            <button
              type="button"
              autoFocus
              className="mt-[20px] flex h-[50px] shrink-0 cursor-pointer items-center justify-center gap-[4px] rounded-[12px] bg-[#5433eb] text-[16px] leading-[22px] font-medium text-white outline-none focus:shadow-[0_0_0_3px_#9c83f8]"
            >
              Continue with
              <svg className="h-[16px] w-[38.4px] translate-y-[9.375%]" viewBox="0 0 60 25" fill="none" role="img">
                <title>Shop</title>
                <path
                  fill="currentColor"
                  d="M7.74 11.067c-2.35-.509-3.396-.708-3.396-1.612 0-.85.708-1.274 2.125-1.274 1.246 0 2.157.544 2.828 1.609.05.082.155.11.24.066l2.644-1.334a.186.186 0 0 0 .076-.259c-1.098-1.9-3.125-2.94-5.794-2.94-3.507 0-5.686 1.727-5.686 4.47 0 2.914 2.653 3.65 5.006 4.16 2.353.509 3.403.708 3.403 1.612 0 .904-.765 1.33-2.293 1.33-1.41 0-2.457-.644-3.09-1.896a.185.185 0 0 0-.25-.082L.916 16.222a.188.188 0 0 0-.082.253c1.046 2.102 3.194 3.284 6.062 3.284 3.653 0 5.86-1.697 5.86-4.526 0-2.83-2.666-3.65-5.015-4.16v-.006ZM21.909 5.324c-1.5 0-2.824.53-3.776 1.476a.093.093 0 0 1-.158-.067V.7a.185.185 0 0 0-.187-.186H14.48a.185.185 0 0 0-.187.186v18.728c0 .105.083.187.187.187h3.308a.185.185 0 0 0 .187-.187v-8.215c0-1.586 1.217-2.803 2.859-2.803 1.641 0 2.83 1.191 2.83 2.803v8.215c0 .105.082.187.187.187h3.308a.185.185 0 0 0 .186-.187v-8.215c0-3.451-2.264-5.888-5.436-5.888ZM34.056 4.786c-1.796 0-3.478.55-4.687 1.344a.187.187 0 0 0-.06.25l1.458 2.487c.054.089.168.12.256.066a5.812 5.812 0 0 1 3.04-.834c2.887 0 5.01 2.035 5.01 4.725 0 2.292-1.7 3.99-3.853 3.99-1.755 0-2.973-1.022-2.973-2.463 0-.825.351-1.501 1.265-1.979a.183.183 0 0 0 .073-.259L32.21 9.787a.186.186 0 0 0-.224-.08c-1.844.683-3.137 2.327-3.137 4.533 0 3.338 2.66 5.829 6.369 5.829 4.333 0 7.448-3 7.448-7.302 0-4.611-3.624-7.98-8.609-7.98ZM52.342 5.295c-1.673 0-3.169.62-4.26 1.707a.092.092 0 0 1-.158-.066V5.627a.185.185 0 0 0-.186-.186h-3.223a.185.185 0 0 0-.187.186v18.7c0 .104.082.186.187.186h3.308a.185.185 0 0 0 .187-.187v-6.131c0-.083.098-.124.158-.07 1.088 1.012 2.527 1.602 4.174 1.602 3.88 0 6.907-3.138 6.907-7.216 0-4.077-3.03-7.216-6.907-7.216Zm-.626 11.265c-2.207 0-3.88-1.754-3.88-4.074s1.67-4.074 3.88-4.074 3.877 1.726 3.877 4.074c0 2.349-1.644 4.074-3.88 4.074h.003Z"
                />
              </svg>
            </button>
            <div className="mt-[14px] flex shrink-0 gap-[10px]">
              <button type="button" className={SOCIAL} aria-label="Continue with Google">
                <svg className="size-[24px]" viewBox="0 0 24 24" fill="none" aria-hidden="true">
                  <path d="M20.581 12.1676C20.581 11.4302 20.5212 10.8921 20.3917 10.334H11.9707V13.6625H16.9136C16.814 14.4896 16.2759 15.7354 15.08 16.5724L15.0632 16.6839L17.7258 18.7465L17.9102 18.7649C19.6044 17.2003 20.581 14.8982 20.581 12.1676Z" fill="#4285F4" />
                  <path d="M11.9714 20.9384C14.393 20.9384 16.426 20.1411 17.9109 18.7659L15.0806 16.5734C14.3233 17.1015 13.3068 17.4703 11.9714 17.4703C9.59958 17.4703 7.58653 15.9057 6.86894 13.7432L6.76376 13.7521L3.99519 15.8947L3.95898 15.9954C5.43389 18.9252 8.46345 20.9384 11.9714 20.9384Z" fill="#34A853" />
                  <path d="M6.86663 13.7431C6.67729 13.185 6.56771 12.587 6.56771 11.9692C6.56771 11.3513 6.67729 10.7534 6.85667 10.1953L6.85166 10.0765L4.0484 7.89941L3.95668 7.94304C3.3488 9.15886 3 10.5242 3 11.9692C3 13.4142 3.3488 14.7795 3.95668 15.9953L6.86663 13.7431Z" fill="#FBBC05" />
                  <path d="M11.9714 6.46802C13.6556 6.46802 14.7916 7.19551 15.4394 7.80346L17.9707 5.33196C16.4161 3.88695 14.393 3 11.9714 3C8.46345 3 5.43389 5.01305 3.95898 7.94292L6.85898 10.1952C7.58653 8.03265 9.59958 6.46802 11.9714 6.46802Z" fill="#EB4335" />
                </svg>
              </button>
              <button type="button" className={SOCIAL} aria-label="Continue with Facebook">
                <svg className="size-[24px]" viewBox="-0.63 -0.63 25.26 25.26" fill="none" aria-hidden="true">
                  <path d="M12 2C6.47715 2 2 6.50607 2 12.0646C2 17.0727 5.63441 21.2265 10.3935 22V16.0185H7.71493V12.896H10.3935V10.5161C10.3935 7.80885 11.9685 6.31341 14.3782 6.31341C15.5324 6.31341 16.7397 6.52438 16.7397 6.52438V9.18274H15.4094C14.0989 9.18274 13.6902 10.0154 13.6902 10.8697V12.896H16.6161L16.1484 16.0185H13.6902V21.986C18.4081 21.1777 22 17.0433 22 12.0646C22 6.50607 17.5228 2 12 2Z" fill="#0865FE" />
                </svg>
              </button>
            </div>
            <div className="my-[14px] flex items-center gap-[14px] text-[rgba(0,0,0,0.56)] before:h-px before:flex-1 before:bg-[#dedede] before:content-[''] after:h-px after:flex-1 after:bg-[#dedede] after:content-['']">or</div>
            <form
              onSubmit={(e) => {
                e.preventDefault()
                setStep('code')
              }}
            >
              <div className={FIELD}>
                <input className={INPUT} type="email" name="email" autoComplete="email" aria-label="Email" placeholder="Email" required value={email} onChange={(e) => setEmail(e.target.value)} />
                <button type="submit" className={SUBMIT} aria-label="Continue">
                  <Arrow />
                </button>
              </div>
              <label className="mt-[14px] flex h-[18.9px] cursor-pointer items-center gap-[8px]">
                <span className="relative size-[20px] shrink-0">
                  <input
                    type="checkbox"
                    name="marketing"
                    className={`${FOCUS} peer absolute inset-0 m-0 size-[20px] cursor-pointer appearance-none rounded-[8px] border border-solid border-transparent bg-white shadow-[inset_0_0_0_1px_#dedede] checked:bg-[#121212] checked:shadow-none`}
                  />
                  <svg className="pointer-events-none absolute top-[5px] left-[5px] size-[10px] text-white opacity-0 peer-checked:opacity-100" viewBox="0 0 14 14" fill="none" stroke="currentColor" strokeWidth="1.6" aria-hidden="true">
                    <path strokeLinecap="round" strokeLinejoin="round" d="m1.5 7.097 3.596 3.602c.104.105.156.157.216.175a.25.25 0 0 0 .16-.004c.059-.022.108-.077.206-.188L12.5 3" />
                  </svg>
                </span>
                Email me with news and offers
              </label>
            </form>
            <p className="m-0 mt-[20px] text-center text-[12px] leading-[16.2px] text-[rgba(0,0,0,0.56)]">
              By continuing, you agree to our{' '}
              <Link href="/policies/terms-of-service" className={`${FOCUS} text-[rgba(0,0,0,0.56)] underline`}>
                Terms of service
              </Link>
            </p>
          </>
        ) : (
          <form
            className="mt-[20px]"
            onSubmit={(e) => {
              e.preventDefault()
              router.push('/')
            }}
          >
            <div className={FIELD}>
              <input
                className={INPUT}
                name="code"
                inputMode="numeric"
                autoComplete="one-time-code"
                pattern="\d{6}"
                aria-label="6-digit code"
                placeholder="6-digit code"
                required
                autoFocus
                value={code}
                onChange={(e) => setCode(e.target.value.replace(/\D/g, '').slice(0, 6))}
              />
              <button type="submit" className={SUBMIT} aria-label="Submit" disabled={code.length !== 6}>
                <Arrow />
              </button>
            </div>
            <button
              type="button"
              className={`${FOCUS} mt-[14px] cursor-pointer text-[#121212] underline`}
              onClick={() => {
                setCode('')
                setStep('email')
              }}
            >
              Sign in with a different email
            </button>
          </form>
        )}
      </main>
      <footer className="flex shrink-0 justify-center py-[20px]">
        <Link href="/policies/privacy-policy" className={`${FOCUS} text-[#121212] no-underline`}>
          Privacy policy
        </Link>
      </footer>
    </div>
  )
}
