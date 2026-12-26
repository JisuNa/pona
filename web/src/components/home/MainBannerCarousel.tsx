'use client'

import { useEffect, useRef, useState } from 'react'
import Link from 'next/link'
import { mainBanners } from '../../data/banners'

const INTERVAL = 4000 // theme: data-autoplay-interval 5s minus 1s for image-only slides
const n = mainBanners.length
// Infinite loop like the theme: [last clone, ...slides, first clone]; position 1 = first real slide.
const loop = [mainBanners[n - 1], ...mainBanners, mainBanners[0]]

export default function MainBannerCarousel() {
  const [pos, setPos] = useState(1)
  const [animating, setAnimating] = useState(false)
  const [drag, setDrag] = useState(0) // swipe offset in %
  const [paused, setPaused] = useState(false)
  const root = useRef<HTMLDivElement>(null)
  const touch = useRef({ x: 0, y: 0, dx: 0, swiping: false, tracking: false })

  const goTo = (p: number) => {
    if (animating) return
    setAnimating(true)
    setPos(p)
  }

  useEffect(() => {
    if (paused) return
    const t = setTimeout(() => goTo(pos + 1), INTERVAL)
    return () => clearTimeout(t)
  })

  const onTransitionEnd = (e: React.TransitionEvent) => {
    if (e.target !== e.currentTarget) return
    setAnimating(false)
    if (pos <= 0) setPos(n)
    else if (pos >= n + 1) setPos(1)
  }

  // touchmove must be non-passive to block vertical scroll while swiping
  useEffect(() => {
    const el = root.current!
    const move = (e: TouchEvent) => {
      const s = touch.current
      if (!s.tracking) return
      const dx = e.touches[0].clientX - s.x
      const dy = e.touches[0].clientY - s.y
      if (!s.swiping && Math.abs(dx) > Math.abs(dy) && Math.abs(dx) > 5) s.swiping = true
      if (s.swiping) {
        e.preventDefault()
        s.dx = dx
        setDrag((dx / el.offsetWidth) * 100)
      }
    }
    el.addEventListener('touchmove', move, { passive: false })
    return () => el.removeEventListener('touchmove', move)
  }, [])

  const onTouchStart = (e: React.TouchEvent) => {
    // Interrupting a transition skips transitionend, so leave a clone position here.
    setAnimating(false)
    if (pos <= 0) setPos(n)
    else if (pos >= n + 1) setPos(1)
    setPaused(true)
    touch.current = { x: e.touches[0].clientX, y: e.touches[0].clientY, dx: 0, swiping: false, tracking: true }
  }
  const onTouchEnd = () => {
    const s = touch.current
    if (!s.tracking) return
    s.tracking = false
    setPaused(false)
    setDrag(0)
    if (!s.swiping) return
    const threshold = root.current!.offsetWidth * 0.15
    if (s.dx < -threshold) goTo(pos + 1)
    else if (s.dx > threshold) goTo(pos - 1)
    else if (s.dx !== 0) setAnimating(true)
  }

  const current = (((pos - 1) % n) + n) % n
  const touchCls = 'touch-pan-y touch-pinch-zoom'
  const navCls = 'opacity-0 pointer-events-none lg:absolute lg:flex lg:items-center lg:justify-center lg:top-1/2 lg:-translate-y-1/2 lg:size-10 lg:rounded-[10px] lg:bg-[#0003] lg:border lg:border-solid lg:border-white/30 lg:backdrop-blur-[2px] lg:cursor-pointer lg:z-10 lg:[transition:opacity_.2s_ease,background_.2s_ease,box-shadow_.2s_ease] lg:group-hover:opacity-100 lg:group-hover:pointer-events-auto lg:hover:bg-[#0006] lg:hover:shadow-[0_2px_8px_#0003] lg:[&_svg]:pointer-events-none'
  return (
    <section className="w-screen max-w-[100vw] ml-[calc(50%-50vw)] overflow-clip">
      <div
        ref={root}
        className={`group relative block w-full aspect-[10/9] md:h-[440px] ${touchCls}`}
        onTouchStart={onTouchStart}
        onTouchEnd={onTouchEnd}
        onTouchCancel={onTouchEnd}
      >
        <div className={`h-full w-full overflow-clip ${touchCls}`}>
          <div
            className={`h-full flex will-change-transform ${touchCls}${animating ? ' transition-transform duration-500 ease-[cubic-bezier(.25,.1,.25,1)]' : ''}`}
            style={{ transform: `translateX(${-pos * 100 + drag}%)` }}
            onMouseEnter={() => setPaused(true)}
            onMouseLeave={() => setPaused(false)}
            onTransitionEnd={onTransitionEnd}
          >
            {loop.map((b, i) => (
              <div key={i} className={`flex-[0_0_100%] w-full h-full relative overflow-hidden ${touchCls}`}>
                <Link href={b.href} className="block absolute inset-0 w-full h-full no-underline text-inherit z-[3]">
                  <img src={b.desktop} alt="" loading={i === 1 ? 'eager' : 'lazy'} width={5760} height={1320} className="absolute inset-0 w-full h-full object-cover max-md:hidden" />
                  <img src={b.mobile} alt="" loading={i === 1 ? 'eager' : 'lazy'} width={1170} height={1053} className="absolute inset-0 w-full h-full object-cover md:hidden" />
                  <div className="absolute w-full h-full top-0 left-0 pointer-events-none z-1 bg-[linear-gradient(180deg,#00000005_0%_50%,#00000014)]"></div>
                  <div className="absolute inset-0 w-full max-w-[1440px] mx-auto flex flex-col justify-end items-start p-[24px_16px_48px_16px] md:p-[40px_16px_24px] z-[2]"></div>
                </Link>
              </div>
            ))}
          </div>
        </div>
        <div className="absolute w-full max-w-[1440px] mx-auto h-full top-0 left-0 right-0 pointer-events-none">
          <div className="typo-13-medium absolute bottom-[40px] right-4 lg:bottom-[28px] lg:right-6 flex items-center gap-[3px] px-[12px] py-[2.5px] rounded-[13px] bg-[#00000026] backdrop-blur-[10px] z-1 pointer-events-auto" aria-live="polite">
            <span className="typo-13-semibold text-semantic-text-strong-inverse">{current + 1}</span>
            <span className="mx-0.5 text-semantic-fill-strong-inverse opacity-[0.7]">/</span>
            <span className="text-semantic-fill-strong-inverse opacity-[0.7]">{n}</span>
          </div>
          <button className={`${navCls} lg:left-[calc((100%-100vw)/2+40px)]`} aria-label="Previous slide" onClick={() => goTo(pos - 1)}>
            <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none">
              <path fillRule="evenodd" clipRule="evenodd" d="M14.6028 4.85254L15.3983 5.64803L9.04607 12.0003L15.3983 18.3525L14.6028 19.148L7.45508 12.0003L14.6028 4.85254Z" fill="white" />
            </svg>
          </button>
          <button className={`${navCls} lg:right-[calc((100%-100vw)/2+40px)]`} aria-label="Next slide" onClick={() => goTo(pos + 1)}>
            <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none">
              <path fillRule="evenodd" clipRule="evenodd" d="M9.39717 4.85254L8.60168 5.64803L14.9539 12.0003L8.60168 18.3525L9.39717 19.148L16.5449 12.0003L9.39717 4.85254Z" fill="white" />
            </svg>
          </button>
        </div>
      </div>
    </section>
  )
}
