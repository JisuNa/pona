'use client'

import { useLayoutEffect, useRef, useState } from 'react'
import { Icon } from './icons'

// search_header + collection_brand_header sections of the collection.brand template.
export default function BrandHeader({ name, description, banner }: { name: string; description: string; banner: string }) {
  const desc = useRef<HTMLSpanElement>(null)
  const [overflow, setOverflow] = useState(false)
  const [expanded, setExpanded] = useState(false)

  // Theme script: show "Show more" only while the description is taller than 40px.
  useLayoutEffect(() => {
    const check = () => setOverflow(desc.current!.getBoundingClientRect().height > 40)
    check()
    const ro = new ResizeObserver(check)
    ro.observe(desc.current!)
    return () => ro.disconnect()
  }, [])

  return (
    <>
      <SearchHeader />
      <div className="relative -mx-4">
        <div className="aspect-[390/208] min-[1025px]:hidden">
          <img src={banner} alt="" width="780" height="468" loading="lazy" className="block h-full w-full object-cover" />
        </div>
        <div className="relative hidden h-[220px] w-full overflow-hidden after:absolute after:inset-0 after:bg-[rgba(0,0,0,0.05)] min-[1025px]:block">
          <img className="block h-full w-full object-cover" src={banner} alt="" width="1025" height="220" loading="lazy" />
          <div className="absolute inset-0 bg-[rgba(236,236,236,0.2)] backdrop-blur-[50px]"></div>
          <img className="absolute top-4 left-[15px] h-[160px] w-[300px] object-cover" src={banner} alt="" width="300" height="160" loading="lazy" />
        </div>
        <div className="relative -mt-7 pr-7 pb-4">
          <div className="bg-white pt-4 pr-5 pb-5 pl-4">
            <h2 className="typo-24-bold mb-[6px]">{name}</h2>
            <div className={`relative ${expanded ? '' : 'max-h-[42px] overflow-hidden'}`}>
              {overflow && !expanded && (
                <button type="button" className="typo-14-regular absolute top-[23px] right-0 z-[1] cursor-pointer bg-white text-palette-gray-550" onClick={() => setExpanded(true)}>
                  <span>...</span> <span className="underline">Show more</span>
                </button>
              )}
              <span ref={desc} className="typo-14-regular block text-semantic-text-secondary">{description}</span>
            </div>
          </div>
        </div>
        <div className="absolute bottom-4 left-0 h-px w-full bg-semantic-divider-thin"></div>
      </div>
    </>
  )
}

// search_header section: shared by the brand collection and search templates.
export function SearchHeader({ q = '' }: { q?: string }) {
  const input = useRef<HTMLInputElement>(null)
  return (
    <div className="relative z-[7] -mx-4 bg-white p-4 md:sticky md:top-[calc(var(--header-height,0px)+var(--announcement-bar-height,0px)+var(--desktop-header-menus-height,0px))]">
      <form action="/search" method="get" role="search" className="relative flex h-12 w-full items-center border border-solid border-semantic-border-strong bg-white pr-10 pl-[42px]">
        <label htmlFor="SearchPageInput--search" className="sr-only">Search</label>
        <Icon name="search" size={24} color="#121212" className="absolute left-3" />
        <input name="type" value="product" type="hidden" />
        <input
          className="peer typo-14-medium h-[48px] w-full appearance-none overflow-hidden rounded-none border-0 bg-transparent px-0 text-ellipsis text-semantic-text-strong outline-none placeholder:text-[rgba(0,0,0,0.7)] [&::-webkit-search-cancel-button]:hidden"
          id="SearchPageInput--search"
          type="search"
          name="q"
          placeholder="Search for products, brands..."
          defaultValue={q}
          key={q}
          ref={input}
        />
        <button
          type="button"
          className="visible absolute right-3 flex h-6 w-6 cursor-pointer items-center justify-center text-semantic-icon-quaternary transition-[opacity,visibility] duration-[125ms] peer-placeholder-shown:invisible peer-placeholder-shown:opacity-0"
          aria-label="Reset search"
          onClick={() => {
            input.current!.value = ''
            input.current!.focus()
          }}
        >
          <Icon name="clear" size={22} />
        </button>
      </form>
    </div>
  )
}
