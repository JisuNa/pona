'use client'

import { Fragment, useEffect, useState } from 'react'

const nowSeconds = () => Math.floor(Date.now() / 1000)

// Starts from the server's clock so hydration matches, then switches to the client's.
function useNow(serverNow: number) {
  const [now, setNow] = useState(serverNow)
  useEffect(() => {
    const tick = () => setNow(nowSeconds())
    const first = setTimeout(tick)
    const t = setInterval(tick, 1000)
    return () => {
      clearTimeout(first)
      clearInterval(t)
    }
  }, [])
  return now
}

// HH:MM:SS as digit boxes.
function Digits({ seconds, digit, dot }: { seconds: number; digit: string; dot: string }) {
  const parts = [Math.floor(seconds / 3600), Math.floor(seconds / 60) % 60, seconds % 60].map((v) => String(v).padStart(2, '0'))
  return (
    <span className="inline-flex items-center text-center">
      {parts.map((v, i) => (
        <Fragment key={i}>
          {i > 0 && (
            <span className="flex flex-col items-center justify-center gap-[4px] px-[4px]">
              <i className={`block size-[2px] rounded-full ${dot}`} />
              <i className={`block size-[2px] rounded-full ${dot}`} />
            </span>
          )}
          <span className="flex gap-[2px]">
            {[...v].map((d, j) => (
              <span key={j} className={`flex h-[19px] w-[16px] items-center justify-center rounded-[4px] typo-13-bold ${digit}`}>{d}</span>
            ))}
          </span>
        </Fragment>
      ))}
    </span>
  )
}

// ponytail: assumes the daily dispatch cutoff is midnight KST (the theme's shipment-timer.js was not archived).
export function ShipmentTimer({ serverNow }: { serverNow: number }) {
  const now = useNow(serverNow)
  return <Digits seconds={86400 - ((now + 9 * 3600) % 86400)} digit="bg-[#F5F5F5] text-[#555555]" dot="bg-[#A3A3A3]" />
}

// Bar under the gallery: whole days left, then HH:MM:SS on the last day; gone outside the deal period.
export function MemberDealTimer({ startsAt, endsAt, serverNow }: { startsAt: number; endsAt: number; serverNow: number }) {
  const now = useNow(serverNow)
  const left = endsAt - now
  if (now < startsAt || left <= 0) return null
  const days = Math.floor(left / 86400)
  return (
    <div className="flex h-[32px] items-center justify-center gap-[6px] px-[10px] whitespace-nowrap bg-semantic-accent-lavendar-background text-[#9e4c88] typo-13-semibold">
      <span>Member Deal ends in</span>
      {days > 0 ? <span className="typo-13-bold text-[#8b3e75]">{days === 1 ? '1 day' : `${days} days`}</span> : <Digits seconds={left} digit="bg-[#f0d9e9] text-[#8b3e75]" dot="bg-[#D9A7CB]" />}
    </div>
  )
}
