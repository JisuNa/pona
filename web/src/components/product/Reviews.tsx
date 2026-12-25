'use client'

import { useEffect, useRef, useState } from 'react'
import type { PdpProduct, PdpReview, ReviewNeed } from '../../data/products'
import { Drawer, HandleSheet } from './Dialogs'
import { FLAGS } from './flags'
import { Icon, Stars } from './Icon'

const NEEDS: ReviewNeed[] = ['Anti-Blemish', 'Anti-Aging', 'Hydration', 'Anti-Dark Spots', 'Anti-Redness']
const SORTS = ['Relevance', 'Most Recent'] as const
const CORAL = 'var(--color-semantic-accent-coral-primary)'

// One slide of the detail view: a photo of a review, or a review without photos.
type Slide = { review: PdpReview; photo: number }
const toSlides = (items: PdpReview[]): Slide[] =>
  items.flatMap((review) => (review.images.length ? review.images : ['']).map((_, photo) => ({ review, photo })))

function AiSummary({ s }: { s: NonNullable<PdpProduct['aiSummary']> }) {
  const line = (text: string) => (
    <div className="flex items-start gap-[4px]">
      <Icon name="ai-reviewer" size={22} />
      <span className="typo-15-semibold text-semantic-accent-coral-primary">{text}</span>
    </div>
  )
  return (
    <div className="p-[16px] mb-[16px] bg-semantic-accent-coral-background rounded-[10px]">
      <div className="flex items-center h-[20px] gap-[6px] mb-[12px]">
        <Icon name="ai" size={20} />
        <span className="typo-16-bold text-semantic-text-strong">AI Summary</span>
        <span className="typo-12-medium text-semantic-text-primary">Reviews from Korea</span>
      </div>
      {line(s.satisfaction)}
      <ul className="mt-[4px] mb-[10px] list-none pl-[6px]">
        {s.points.map((t) => (
          <li
            key={t}
            className="relative pl-[22px] typo-14-regular text-semantic-text-primary before:content-[''] before:absolute before:left-[10px] before:top-[10px] before:size-[2px] before:rounded-full before:bg-semantic-text-primary"
          >
            {t}
          </li>
        ))}
      </ul>
      {line(s.highlight)}
    </div>
  )
}

function Flag({ country }: { country: string }) {
  const flag = FLAGS[country]
  return flag && <img className="block size-[20px] rounded-full border border-solid border-[#EBEBEB]" src={flag.src} width={20} height={20} alt={flag.alt} loading="lazy" />
}

// Stars, name, date, shade and needs. Shared by the list and the detail view, which draws its own stars.
function ReviewHead({ review: r, stars }: { review: PdpReview; stars: React.ReactNode }) {
  return (
    <div className="flex items-start justify-between pt-[16px] pb-[20px] px-[16px]">
      <div>
        <div className="flex items-center gap-[6px]">
          {stars}
          <Flag country={r.country} />
          <span className="typo-13-medium text-semantic-text-strong">{r.username}</span>
        </div>
        {(r.shade || r.needs) && (
          <div className="flex flex-col gap-[2px] mt-[8px] typo-13-medium text-semantic-text-tertiary">
            {r.shade && <span>Shade: {r.shade}</span>}
            {r.needs && <span>Needs: {r.needs.join(', ')}</span>}
          </div>
        )}
      </div>
      <span className="typo-13-medium text-semantic-text-tertiary">{r.date}</span>
    </div>
  )
}

function DetailStars({ rating }: { rating: number }) {
  return (
    <div className="flex items-center gap-[1px]" role="img" aria-label={`${rating} out of 5 stars`}>
      {[0, 1, 2, 3, 4].map((i) => (
        <svg key={i} width="16" height="16" viewBox="0 0 16 16" fill="none" aria-hidden="true">
          <path d="M8 1.333l1.885 3.82 4.215.614-3.05 2.973.72 4.193L8 10.847l-3.77 1.986.72-4.193-3.05-2.973 4.215-.614L8 1.333z" fill={i < Math.round(rating) ? CORAL : '#D9D9D9'} />
        </svg>
      ))}
    </div>
  )
}

// Text longer than 10 lines is cut, with "... See more" over the end of the last line. It expands for good.
function ReviewText({ text, lang }: { text: string; lang?: string }) {
  const [expanded, setExpanded] = useState(false)
  const [overflows, setOverflows] = useState(false)
  const ref = useRef<HTMLParagraphElement>(null)

  // Has no size until the drawer opens; the observer also covers window resizes.
  useEffect(() => {
    const p = ref.current!
    const observer = new ResizeObserver(() => setOverflows(p.scrollHeight > p.clientHeight))
    observer.observe(p)
    return () => observer.disconnect()
  }, [text])

  return (
    <div className="relative px-[16px] mb-[8px]">
      <p ref={ref} className={`m-0 typo-15-regular text-semantic-text-primary ${expanded ? '' : 'line-clamp-10'}`} lang={lang}>{text}</p>
      {overflows && !expanded && (
        <button
          type="button"
          className="absolute right-[16px] bottom-0 pl-[1px] bg-white typo-14-medium text-semantic-text-secondary"
          onClick={(e) => {
            e.stopPropagation()
            setExpanded(true)
          }}
        >
          <span>...</span> <span className="underline text-semantic-text-tertiary">See more</span>
        </button>
      )}
    </div>
  )
}

function ReviewItem({ review: r, onOpen }: { review: PdpReview; onOpen: () => void }) {
  const [original, setOriginal] = useState(false)
  return (
    <div className="relative cursor-pointer border-solid border-semantic-divider not-first:border-t-[1px] not-first:-mt-[1px] has-[.sr-only:focus-visible]:outline-2 -outline-offset-2" onClick={onOpen}>
      <ReviewHead review={r} stars={<Stars rating={r.rating} color={CORAL} />} />
      {/* Keyboard way in; its click bubbles to the row. */}
      <button type="button" className="sr-only">View review by {r.username}</button>
      {r.images.length > 0 && (
        <div className="flex gap-[4px] overflow-x-auto overflow-y-hidden px-[16px] mb-[20px] [scrollbar-width:none]">
          {r.images.map((src, i) => (
            <img key={src} src={src} alt={`Review image ${i + 1}`} loading="lazy" className="block shrink-0 size-[140px] rounded-[3px] object-cover" />
          ))}
        </div>
      )}
      <ReviewText text={original && r.original ? r.original : r.content} lang={original ? 'ko' : undefined} />
      {r.original && (
        <button
          type="button"
          className="block h-[21px] ml-[16px] underline typo-14-medium text-semantic-text-tertiary"
          onClick={(e) => {
            e.stopPropagation()
            setOriginal(!original)
          }}
        >
          {original ? 'See translation' : 'View Original Review'}
        </button>
      )}
      <div className="h-[24px]"></div>
    </div>
  )
}

function SeeMore({ className = '', onClick }: { className?: string; onClick: () => void }) {
  return (
    <button type="button" className={`absolute inset-0 items-center justify-center bg-[rgba(0,0,0,0.62)] typo-13-bold text-white ${className}`} onClick={onClick}>
      See more
    </button>
  )
}

export default function Reviews({ p }: { p: PdpProduct }) {
  const r = p.reviews
  const items = r?.items ?? []
  const photos = toSlides(items.filter((it) => it.images.length))

  const list = useRef<HTMLDialogElement>(null)
  const filter = useRef<HTMLDialogElement>(null)
  const sorter = useRef<HTMLDialogElement>(null)
  const thumbs = useRef<HTMLDialogElement>(null)
  const viewer = useRef<HTMLDialogElement>(null)
  const track = useRef<HTMLDivElement>(null)

  const [sort, setSort] = useState<(typeof SORTS)[number]>('Relevance')
  const [checked, setChecked] = useState<ReviewNeed[]>([]) // ticked in the filter drawer
  const [applied, setApplied] = useState<ReviewNeed[]>([]) // in effect on the list
  const [detail, setDetail] = useState<{ slides: Slide[]; index: number }>({ slides: [], index: 0 })

  useEffect(() => {
    if (!detail.slides.length || !track.current) return
    viewer.current?.showModal()
    track.current.scrollLeft = detail.index * track.current.clientWidth
    for (const slide of track.current.children) slide.scrollTop = 0
  }, [detail])

  const matching = (needs: ReviewNeed[]) => (needs.length ? items.filter((it) => it.needs?.some((n) => needs.includes(n))) : items)
  const shown = [...matching(applied)]
  if (sort === 'Most Recent') shown.sort((a, b) => b.date.localeCompare(a.date))

  const openPhoto = (index: number) => setDetail({ slides: photos, index })
  const openReview = (review: PdpReview) => {
    const slides = toSlides(shown)
    setDetail({ slides, index: slides.findIndex((s) => s.review === review) })
  }
  const openList = () => list.current?.showModal()
  const openThumbs = () => thumbs.current?.showModal()

  const header = 'flex items-center justify-between w-full h-[56px]'
  return (
    <div id="pdp-reviews" className="w-full scroll-mt-[calc(var(--header-height,0px)+var(--announcement-bar-height,0px)+var(--desktop-header-menus-height,0px))]">
      <div className="h-[56px] -mx-[16px] px-[16px] border-t-[1px] border-solid border-semantic-fill-secondary">
        {r ? (
          <button type="button" className={header} aria-haspopup="dialog" onClick={openList}>
            <span className="typo-16-bold text-semantic-text-strong">Reviews</span>
            <span className="flex items-center gap-[2px]">
              <Stars rating={r.rating} />
              <span className="typo-13-medium text-semantic-text-primary">
                {r.rating.toFixed(1)} ({r.count.toLocaleString('en')} reviews)
              </span>
              <Icon name="chevron-right" size={20} color="var(--color-semantic-icon-strong)" />
            </span>
          </button>
        ) : (
          <div className={header}>
            <span className="typo-16-bold text-semantic-text-strong">Reviews</span>
          </div>
        )}
      </div>
      {p.aiSummary && r && <AiSummary s={p.aiSummary} />}
      {photos.length > 0 && (
        <div className="grid grid-cols-4 md:grid-cols-8 gap-[4px] mb-[16px]">
          {photos.slice(0, 8).map(({ review, photo }, i) => (
            <div key={review.images[photo]} className={`relative aspect-square rounded-[2px] overflow-hidden ${i > 3 ? 'max-md:hidden' : ''}`}>
              <button type="button" className="block size-full" onClick={() => openPhoto(i)}>
                <img src={review.images[photo]} alt={`Review image ${i + 1}`} loading="lazy" className="block w-full h-full object-cover" />
              </button>
              {/* "See more" sits on the last visible image: the 4th on mobile, the 8th from md up. */}
              {i === 3 && photos.length > 4 && <SeeMore className="flex md:hidden" onClick={openThumbs} />}
              {i === 7 && photos.length > 8 && <SeeMore className="hidden md:flex" onClick={openThumbs} />}
            </div>
          ))}
        </div>
      )}
      {items.slice(0, 3).map((it, i) => (
        <div key={i} className="cursor-pointer" onClick={openList}>
          <div className="h-[1px] -mx-[16px] bg-semantic-divider-thin"></div>
          <div className="flex items-center justify-between h-[44px]">
            <div className="flex items-center gap-[6px]">
              <Stars rating={it.rating} />
              <Flag country={it.country} />
              <span className="typo-13-medium text-semantic-text-primary">{it.username}</span>
            </div>
            <span className="typo-13-medium text-semantic-text-tertiary">{it.date}</span>
          </div>
          <div className="flex justify-between items-start gap-[10px] pb-[16px]">
            <p className="flex-1 m-0 line-clamp-2 typo-13-regular text-semantic-text-primary">{it.content}</p>
            {it.images[0] && <img src={it.images[0]} alt="User review image" loading="lazy" className="block size-[44px] object-cover" />}
          </div>
        </div>
      ))}
      {r && r.count >= 4 && (
        <button type="button" className="flex items-center justify-center w-full h-[40px] mt-[17px] mb-[32px] border border-solid border-semantic-border-secondary typo-14-semibold text-semantic-text-primary" aria-haspopup="dialog" onClick={openList}>
          View more reviews ({r.count.toLocaleString('en')})
        </button>
      )}

      {r && (
        <>
          <Drawer ref={list} id="reviews-drawer" title="Reviews" back>
            <div className="shrink-0 h-[1px] bg-semantic-divider"></div>
            <div className="flex-1 overflow-y-auto overflow-x-hidden">
              <div className="flex items-center h-[52px] px-[16px]">
                <p className="m-0 mr-[8px] typo-18-bold text-semantic-text-strong">{r.rating.toFixed(1)}</p>
                <Stars rating={r.rating} color={CORAL} box={22} star={18} />
                <span className="typo-13-medium text-semantic-text-primary">({r.count.toLocaleString('en')})</span>
              </div>
              {p.aiSummary && (
                <div className="px-[16px]">
                  <AiSummary s={p.aiSummary} />
                </div>
              )}
              {photos.length > 0 && (
                <div className="grid grid-cols-4 gap-[4px] mb-[16px] px-[16px]">
                  {photos.slice(0, 8).map(({ review, photo }, i) => (
                    <div key={review.images[photo]} className="relative aspect-square rounded-[2px] overflow-hidden">
                      <button type="button" className="block size-full" onClick={() => openPhoto(i)}>
                        <img src={review.images[photo]} alt={`Review image ${i + 1}`} loading="lazy" className="block size-full object-cover" />
                      </button>
                      {i === 7 && photos.length > 8 && <SeeMore className="flex" onClick={openThumbs} />}
                    </div>
                  ))}
                </div>
              )}
              <div className="h-[8px] bg-semantic-divider"></div>
              <div className="flex items-center justify-between h-[64px] px-[16px]">
                <button
                  type="button"
                  className={`flex items-center gap-[2px] h-[40px] px-[16px] border border-solid rounded-[2px] ${applied.length ? 'bg-[#1a1a1a] border-[#1a1a1a] text-white' : 'border-semantic-border-secondary text-[rgb(0_0_0/0.81)]'}`}
                  aria-haspopup="dialog"
                  onClick={() => filter.current?.showModal()}
                >
                  <span className="typo-14-medium">
                    Needs{applied.length > 0 && <span className="text-semantic-accent-coral-primary"> {applied.length}</span>}
                  </span>
                  <Icon name="caret" size={16} />
                </button>
                <button type="button" className="flex items-center gap-[8px] py-[8px] text-semantic-text-primary" aria-haspopup="dialog" onClick={() => sorter.current?.showModal()}>
                  <span className="typo-14-medium text-semantic-text-strong">{sort}</span>
                  <Icon name="sort" size={16} />
                </button>
              </div>
              <div className="h-[1px] bg-semantic-divider"></div>
              {shown.map((it) => (
                <ReviewItem key={it.username + it.date + it.content} review={it} onOpen={() => openReview(it)} />
              ))}
              {!shown.length && <p className="m-0 py-[40px] text-center typo-14-regular text-semantic-text-secondary">No reviews found</p>}
            </div>
          </Drawer>

          <Drawer ref={filter} id="review-filter-drawer" title="Filter" button="right-[16px] top-[6px] size-[40px]">
            <div className="shrink-0 h-[1px] bg-semantic-divider"></div>
            <fieldset className="flex-1 min-h-0 overflow-y-auto m-0 p-0 px-[16px] border-none">
              <legend className="flex items-center h-[56px] p-0 typo-16-bold text-semantic-text-strong">Needs</legend>
              {NEEDS.map((need) => (
                <label key={need} className="relative flex items-center h-[56px] pl-[16px] border-b border-solid border-semantic-divider cursor-pointer has-[:focus-visible]:outline-2 -outline-offset-2">
                  <input
                    type="checkbox"
                    className="peer sr-only"
                    checked={checked.includes(need)}
                    onChange={(e) => setChecked(e.target.checked ? [...checked, need] : checked.filter((n) => n !== need))}
                  />
                  <span className="flex items-center justify-center size-[24px]">
                    {checked.includes(need) ? <Icon name="check" size={22} color="#262626" /> : <Icon name="uncheck" size={22} color="var(--color-semantic-icon-teritary)" />}
                  </span>
                  <span className="pl-[6px] typo-16-medium text-semantic-text-primary">{need}</span>
                </label>
              ))}
            </fieldset>
            <div className="shrink-0 flex items-center gap-[12px] py-[8px] px-[16px] mb-[max(16px,env(safe-area-inset-bottom))] border-t border-solid border-semantic-divider">
              <button type="button" className="flex items-center justify-center size-[48px] border border-solid border-semantic-border-secondary text-semantic-icon-primary" aria-label="Reset filters" onClick={() => setChecked([])}>
                <Icon name="reset" size={24} />
              </button>
              <button
                type="button"
                className="flex-1 flex items-center justify-center gap-[4px] h-[48px] bg-semantic-fill-strong text-semantic-text-strong-inverse"
                onClick={() => {
                  setApplied(checked)
                  filter.current?.close()
                }}
              >
                <span className="typo-16-bold">Results</span>
                <span className="typo-15-bold text-semantic-text-quaternary">({(checked.length ? matching(checked).length : r.count).toLocaleString('en')})</span>
              </button>
            </div>
          </Drawer>

          <HandleSheet ref={sorter} label="Sort reviews">
            <div className="pb-[20px]">
              {SORTS.map((name, i) => (
                <div key={name}>
                  {i > 0 && <div className="h-[1px] mx-[20px] bg-semantic-divider"></div>}
                  <button
                    type="button"
                    className="flex items-center justify-between w-full h-[56px] px-[20px] transition-colors duration-200 hover:bg-[rgba(0,0,0,0.02)] active:bg-[rgba(0,0,0,0.04)]"
                    aria-pressed={sort === name}
                    onClick={() => {
                      setSort(name)
                      sorter.current?.close()
                    }}
                  >
                    <span className="typo-16-medium text-semantic-text-strong">{name}</span>
                    <Icon name="checkmark" size={20} className={`transition-opacity duration-200 ${sort === name ? '' : 'opacity-0'}`} />
                  </button>
                </div>
              ))}
            </div>
          </HandleSheet>

          <Drawer ref={thumbs} id="review-thumbnail-drawer" title="Customer Photos" back>
            <div className="shrink-0 h-[1px] bg-semantic-divider"></div>
            <div className="flex-1 overflow-y-auto overflow-x-hidden">
              <div className="grid grid-cols-3 gap-[4px]">
                {photos.map(({ review, photo }, i) => (
                  <button key={review.images[photo]} type="button" className="block aspect-square overflow-hidden" onClick={() => openPhoto(i)}>
                    <img src={review.images[photo]} alt={`Customer photo ${i + 1}`} loading="lazy" className="block size-full object-cover" />
                  </button>
                ))}
              </div>
            </div>
            <div className="absolute bottom-[24px] right-[24px] flex items-center justify-center min-w-[40px] h-[40px] px-[12px] rounded-[20px] bg-[rgba(0,0,0,0.6)] typo-14-bold text-white">{photos.length}</div>
          </Drawer>

          <Drawer ref={viewer} id="review-detail-drawer" title="Reviews" button="right-0 top-[6px] size-[40px]">
            <div className="shrink-0 h-[1px] bg-semantic-divider"></div>
            <div ref={track} tabIndex={0} role="group" aria-label="Reviews, scroll sideways for more" className="flex-1 min-h-0 flex overflow-x-auto overflow-y-hidden snap-x snap-mandatory [scrollbar-width:none]">
              {detail.slides.map(({ review, photo }, i) => (
                <div key={i} className="shrink-0 w-full h-full overflow-x-hidden overflow-y-auto overscroll-y-contain snap-start snap-always">
                  <ReviewHead review={review} stars={<DetailStars rating={review.rating} />} />
                  {review.images[photo] && (
                    <div className="relative aspect-square">
                      <img src={review.images[photo]} alt={`Photo ${photo + 1} by ${review.username}`} loading="lazy" className="block size-full object-cover" />
                      {review.images.length > 1 && (
                        <span className="absolute bottom-[12px] right-[12px] px-[8px] py-[2px] rounded-[10px] bg-[rgba(0,0,0,0.5)] typo-12-medium text-white">
                          {photo + 1} / {review.images.length}
                        </span>
                      )}
                    </div>
                  )}
                  <p className="m-0 px-[16px] pt-[20px] pb-[60px] typo-15-regular text-semantic-text-primary">{review.content}</p>
                </div>
              ))}
            </div>
          </Drawer>
        </>
      )}
    </div>
  )
}
