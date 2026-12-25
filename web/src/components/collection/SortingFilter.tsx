'use client'

import { useEffect, useRef, useState } from 'react'
import { Icon } from './icons'

type Props = { sorts: [string, string][]; value: string; onChange: (v: string) => void; className?: string }

const fg = 'text-[rgba(0,0,0,0.81)]' // theme --color-foreground

// sorting-filter-component: popover from 1024px, bottom sheet below.
export default function SortingFilter({ sorts, value, onChange, className = '' }: Props) {
  const [popover, setPopover] = useState(false)
  const [sheet, setSheet] = useState(false)
  const root = useRef<HTMLDivElement>(null)
  const label = sorts.find(([v]) => v === value)?.[1]

  useEffect(() => {
    if (!popover && !sheet) return
    const close = (e: MouseEvent) => !root.current!.contains(e.target as Node) && setPopover(false)
    const esc = (e: KeyboardEvent) => {
      if (e.key !== 'Escape') return
      setPopover(false)
      setSheet(false)
    }
    document.addEventListener('click', close)
    document.addEventListener('keydown', esc)
    return () => {
      document.removeEventListener('click', close)
      document.removeEventListener('keydown', esc)
    }
  }, [popover, sheet])

  const pick = (v: string) => {
    onChange(v)
    setPopover(false)
    setSheet(false)
  }

  return (
    <div className={`relative text-[14px] leading-[1.6] ${fg} ${className}`} ref={root}>
      <div className="relative hidden lg:block">
        <button type="button" className="inline-flex items-center gap-1 cursor-pointer focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-black" aria-haspopup="listbox" aria-expanded={popover} onClick={() => setPopover(!popover)}>
          <span>{label}</span>
          <Icon name="caret" size={16} className={`transition-transform duration-200 ${popover ? 'rotate-[180deg]' : ''}`} />
        </button>
        <div className="absolute top-[calc(100%+8px)] right-0 z-[999] min-w-[216px] rounded-lg bg-white shadow-[0_4px_24px_#0000001f]" role="listbox" aria-label="Sort" hidden={!popover}>
          {sorts.map(([v, l]) => (
            <button
              key={v}
              type="button"
              className={`flex w-full h-[48px] items-center justify-between px-4 py-3 text-left cursor-pointer transition-colors duration-150 border-t border-solid border-semantic-divider-thin first:border-t-0 hover:bg-[#f5f5f5] focus-visible:bg-[#f5f5f5] ${v === value ? 'font-medium' : ''}`}
              role="option"
              aria-selected={v === value}
              onClick={() => pick(v)}
            >
              <span>{l}</span>
              {v === value && <Icon name="checkmark" size={24} className="-m-1" />}
            </button>
          ))}
        </div>
      </div>
      <button type="button" className="inline-flex items-center gap-1 cursor-pointer lg:hidden focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-black" onClick={() => setSheet(true)}>
        <span className="typo-14-medium">{label}</span>
        <Icon name="sort" size={16} color="var(--color-semantic-icon-primary)" />
      </button>
      <div className={`fixed inset-0 z-[1000] bg-[#0006] transition-[opacity,visibility] duration-300 ${sheet ? 'visible opacity-100' : 'invisible opacity-0'}`} onClick={() => setSheet(false)}></div>
      <div
        className={`fixed inset-x-0 bottom-0 z-[1001] max-h-[70vh] overflow-y-auto rounded-t-[12px] bg-white transition-[translate,visibility] duration-300 ${sheet ? 'visible translate-y-0' : 'invisible translate-y-[100%]'}`}
        role="dialog"
        aria-modal="true"
        aria-label="Sort"
      >
        <div role="listbox" aria-label="Sort" className="pt-6 pb-[calc(16px+env(safe-area-inset-bottom,0px))]">
          {sorts.map(([v, l], i) => (
            <button key={v} type="button" className="relative flex w-full h-[56px] items-center justify-between px-5 py-4 text-left text-[16px] cursor-pointer active:bg-[#f5f5f5] focus-visible:bg-[#f5f5f5]" role="option" aria-selected={v === value} onClick={() => pick(v)}>
              {i > 0 && <span className="absolute top-0 left-4 h-px w-[calc(100%-32px)] bg-semantic-divider-thin"></span>}
              <span className="text-semantic-text-strong typo-16-semibold">{l}</span>
              {v === value && <Icon name="checkmark" size={24} className="-m-1" />}
            </button>
          ))}
        </div>
      </div>
    </div>
  )
}
