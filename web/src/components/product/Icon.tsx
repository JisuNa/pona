import { useId } from 'react'
import { ICONS, type IconName } from './icons'

export function Icon({ name, size, color, className = '' }: { name: IconName; size: number; color?: string; className?: string }) {
  return (
    <span
      className={`inline-flex items-center justify-center shrink-0 pointer-events-none [&>svg]:size-full ${className}`}
      style={{ width: size, height: size, color }}
      aria-hidden="true"
      dangerouslySetInnerHTML={{ __html: ICONS[name] }}
    />
  )
}

// Raw inline svg (no wrapper), e.g. bullets and the FedEx logo.
export function RawSvg({ name }: { name: IconName }) {
  return <span style={{ display: 'contents' }} dangerouslySetInnerHTML={{ __html: ICONS[name] }} />
}

const STAR_PATH =
  'M4.99316 0L6.5361 3.12633L9.98621 3.62766L7.48969 6.06117L8.07904 9.49734L4.99316 7.875L1.90729 9.49734L2.49664 6.06117L0.000117302 3.62766L3.45023 3.12633L4.99316 0Z'

// Same output as the theme's runtime renderStars(): 5 gradient-filled stars.
export function Stars({ rating, color = '#121212', box = 18, star = 13.5 }: { rating: number; color?: string; box?: number; star?: number }) {
  const id = useId()
  return (
    <div className="flex items-center" role="img" aria-label={`${rating} out of 5 stars`}>
      {[0, 1, 2, 3, 4].map((i) => {
        const fill = Math.round(Math.min(1, Math.max(0, rating - i)) * 1000) / 10
        const gid = `${id}s${i}`
        return (
          <div key={i} style={{ display: 'inline-flex', alignItems: 'center', width: box, height: box, marginLeft: i > 0 ? (box > 18 ? '-1px' : '-2px') : '0' }}>
            <svg xmlns="http://www.w3.org/2000/svg" width={star} height={star} viewBox="0 0 10 10" fill="none" style={{ display: 'inline-block', verticalAlign: 'middle' }}>
              <defs>
                <linearGradient id={gid} x1="0" y1="0" x2="10" y2="0" gradientUnits="userSpaceOnUse">
                  <stop offset={`${fill}%`} stopColor={color} />
                  <stop offset={`${fill}%`} stopColor="#D9D9D9" />
                </linearGradient>
              </defs>
              <path d={STAR_PATH} fill={`url(#${gid})`} />
            </svg>
          </div>
        )
      })}
    </div>
  )
}
