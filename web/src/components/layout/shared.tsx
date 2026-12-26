import { useEffect, type AnchorHTMLAttributes, type CSSProperties, type ReactNode, type RefObject } from 'react'
import Link from 'next/link'

// Internal paths use the router; absolute URLs stay plain anchors opening a new tab (as in the original).
export function NavLink({ href, ...rest }: AnchorHTMLAttributes<HTMLAnchorElement> & { href: string; 'data-text'?: string }) {
  return href.startsWith('http') ? <a href={href} target="_blank" rel="noopener" {...rest} /> : <Link href={href} {...rest} />
}

// Icon box: the svg fills it (theme's icon snippet). iconColor sets the svg's currentColor.
export function Icon({ size, className = '', iconColor, children }: { size: number; className?: string; iconColor?: string; children: ReactNode }) {
  const style = { width: size, minWidth: size, height: size, minHeight: size, color: iconColor } as CSSProperties
  return (
    <span className={`pointer-events-none inline-flex items-center justify-center [&>svg]:size-full ${className}`} style={style} aria-hidden="true">
      {children}
    </span>
  )
}

// Opens/closes a native <dialog> as a modal (top layer + ::backdrop), like the theme's dialog.js.
export function useModal(ref: RefObject<HTMLDialogElement | null>, open: boolean) {
  useEffect(() => {
    const d = ref.current
    if (!d) return
    if (open && !d.open) d.showModal()
    if (!open && d.open) d.close()
  }, [ref, open])
}

// html[scroll-lock] (layout.css) locks page scroll while the drawer is open.
export function useScrollLock(locked: boolean) {
  useEffect(() => {
    if (!locked) return
    document.documentElement.setAttribute('scroll-lock', '')
    return () => document.documentElement.removeAttribute('scroll-lock')
  }, [locked])
}

const LOGO_PATHS = [
  'M32.5731 4.81714C29.5723 4.81714 27.0305 7.52722 27.0305 10.8703C27.0305 14.2135 29.5723 16.9235 32.5731 16.9235C35.5739 16.9235 38.1157 14.2135 38.1157 10.8703C38.1157 7.52722 35.5739 4.81714 32.5731 4.81714ZM32.5731 15.0882C31.2766 15.0882 30.2254 13.2001 30.2254 10.8703C30.2254 8.54058 31.2766 6.65248 32.5731 6.65248C33.8696 6.65248 34.9207 8.54058 34.9207 10.8703C34.9207 13.2001 33.8696 15.0882 32.5731 15.0882Z',
  'M6.88929 1.41399C5.79542 1.33057 4.77359 1.66181 4.09114 2.08262V0.5L1 2.17095V16.4771H4.09236V3.78056C4.31456 3.49961 5.0617 3.18064 6.03349 3.31559C6.62437 3.39779 7.30437 3.77074 7.62301 4.35349C8.17849 5.36808 7.89281 7.23778 4.94206 9.56386L7.1713 11.544C7.1713 11.544 12.7029 7.18748 10.1636 3.15119C9.5214 2.13046 8.33109 1.52441 6.89051 1.41399H6.88929Z',
  'M13.6564 4.59278C14.6233 4.59278 15.4071 3.80513 15.4071 2.8335C15.4071 1.86188 14.6233 1.07422 13.6564 1.07422C12.6896 1.07422 11.9058 1.86188 11.9058 2.8335C11.9058 3.80513 12.6896 4.59278 13.6564 4.59278Z',
  'M11.1621 8.40941H12.3695V16.4759H15.3764V5.13989L11.1621 7.41445V8.40941Z',
  'M55.4784 5.07007C54.2673 5.07007 53.1893 5.49087 52.6168 6.67477H52.3714V5.1584H49.4841V16.476H52.3714V11.5416C52.3714 10.9454 52.4544 9.48913 52.6937 8.87449C53.4006 7.05877 54.8472 7.56668 54.8472 7.56668C55.6786 7.84885 56.1779 8.8205 56.1779 10.5773V16.476H58.9199V8.93951C58.7869 5.08724 55.4784 5.07007 55.4784 5.07007Z',
  'M23.207 8.98613C23.207 9.58238 23.1288 10.9748 22.9042 11.5956C22.2682 13.3537 20.7946 12.9795 20.7946 12.9795C19.94 12.7501 19.4004 11.7073 19.4004 9.95043V5.26392H16.7036V11.4938C16.7402 13.9131 18.0209 14.9694 19.0354 15.2921C19.0354 15.2921 21.5235 16 23.0263 14.2664H23.207V19.5001H26.0942V5.26514H23.207V8.98736V8.98613Z',
  'M45.0475 5.07007C43.8364 5.07007 42.7584 5.49087 42.1859 6.67477H41.9405V5.1584H39.0532V16.476H41.9405V11.5416C41.9405 10.9454 42.0235 9.48913 42.2628 8.87449C42.9696 7.05877 44.4163 7.56668 44.4163 7.56668C45.2477 7.84885 45.747 8.8205 45.747 10.5773V16.476H48.489V8.93951C48.356 5.08724 45.0475 5.07007 45.0475 5.07007Z',
  'M71 16.4759L69.7901 14.6173V5.1743H67.2935V6.44408H67.0481C66.3474 5.4577 65.4122 4.98169 64.4636 4.98169C61.6032 4.98169 59.6902 7.68932 59.6902 10.9208C59.6902 14.1523 61.674 16.7716 64.449 16.7716C65.4794 16.7716 66.55 16.2281 67.0494 15.3926H67.2947V16.4771H71.0012L71 16.4759ZM64.5601 14.6896C63.36 14.6896 62.2845 13.0015 62.2845 10.9196C62.2845 8.83763 63.3612 7.14951 64.5601 7.14951C65.7589 7.14951 66.7319 8.83763 66.7319 10.9196C66.7319 13.0015 65.7589 14.6896 64.5601 14.6896Z',
]

export const Logo = ({ className }: { className: string }) => (
  <svg className={className} xmlns="http://www.w3.org/2000/svg" width="71px" height="20px" viewBox="0 0 71 20" fill="currentColor">
    {LOGO_PATHS.map((d) => (
      <path key={d} d={d} fill="black" />
    ))}
  </svg>
)

export const SearchSvg = () => (
  <svg xmlns="http://www.w3.org/2000/svg" width="28" height="28" viewBox="0 0 28 28" fill="none">
    <path fillRule="evenodd" clipRule="evenodd" d="M12.25 5.46875C8.50482 5.46875 5.46875 8.50482 5.46875 12.25C5.46875 15.9952 8.50482 19.0312 12.25 19.0312C13.8863 19.0312 15.3872 18.4517 16.5587 17.4867L21.411 22.339L22.339 21.411L17.4867 16.5587C18.4517 15.3872 19.0312 13.8863 19.0312 12.25C19.0312 8.50482 15.9952 5.46875 12.25 5.46875ZM6.78125 12.25C6.78125 9.22969 9.22969 6.78125 12.25 6.78125C15.2703 6.78125 17.7187 9.22969 17.7187 12.25C17.7187 15.2703 15.2703 17.7187 12.25 17.7187C9.22969 17.7187 6.78125 15.2703 6.78125 12.25Z" fill="currentColor" />
  </svg>
)

export const CloseSvg = () => (
  <svg xmlns="http://www.w3.org/2000/svg" width="28" height="28" viewBox="0 0 28 28" fill="none">
    <path d="M14 14.928L7.90153 21.0265L6.97346 20.0984L13.0719 13.9999L6.97346 7.90147L7.90153 6.97339L14 13.0719L20.0985 6.97339L21.0265 7.90147L14.9281 13.9999L21.0265 20.0984L20.0985 21.0265L14 14.928Z" fill="currentColor" />
  </svg>
)

export const AccountSvg = () => (
  <svg xmlns="http://www.w3.org/2000/svg" width="28" height="28" viewBox="0 0 28 28" fill="none">
    <path fillRule="evenodd" clipRule="evenodd" d="M17.9375 9.1875C17.9375 11.3621 16.1746 13.125 14 13.125C11.8254 13.125 10.0625 11.3621 10.0625 9.1875C10.0625 7.01288 11.8254 5.25 14 5.25C16.1746 5.25 17.9375 7.01288 17.9375 9.1875ZM16.625 9.1875C16.625 10.6372 15.4497 11.8125 14 11.8125C12.5503 11.8125 11.375 10.6372 11.375 9.1875C11.375 7.73775 12.5503 6.5625 14 6.5625C15.4497 6.5625 16.625 7.73775 16.625 9.1875Z" fill="currentColor" />
    <path fillRule="evenodd" clipRule="evenodd" d="M20.314 14.875H7.80182L5.25 22.75H22.75L20.314 14.875ZM20.9701 21.4375L19.3461 16.1875H8.7562L7.05499 21.4375H20.9701Z" fill="currentColor" />
  </svg>
)

export const ChevronRightSvg = () => (
  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 20 20" fill="none">
    <path fillRule="evenodd" clipRule="evenodd" d="M7.83139 4.04395L7.16847 4.70686L12.462 10.0004L7.16847 15.2939L7.83139 15.9569L13.7878 10.0004L7.83139 4.04395Z" fill="currentColor" />
  </svg>
)

export const ChevronLeftSvg = () => (
  <svg xmlns="http://www.w3.org/2000/svg" width="28" height="28" viewBox="0 0 28 28" fill="none">
    <path fillRule="evenodd" clipRule="evenodd" d="M17.0363 5.66113L17.9644 6.58921L10.5534 14.0002L17.9644 21.4111L17.0363 22.3392L8.69727 14.0002L17.0363 5.66113Z" fill="currentColor" />
  </svg>
)

export const ChevronDownSvg = () => (
  <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 16 16" fill="none">
    <path fillRule="evenodd" clipRule="evenodd" d="M12.8535 6.35348L12.1464 5.64637L7.99996 9.79282L3.85352 5.64637L3.14641 6.35348L7.99996 11.207L12.8535 6.35348Z" fill="currentColor" />
  </svg>
)

export const CartSvg = () => (
  <svg xmlns="http://www.w3.org/2000/svg" width="28" height="28" viewBox="0 0 28 28" fill="none">
    <path fillRule="evenodd" clipRule="evenodd" d="M10.7188 8.75V7.875C10.7188 6.82192 11.1202 5.98389 11.7593 5.41576C12.3864 4.85837 13.2039 4.59375 14 4.59375C14.7961 4.59375 15.6136 4.85837 16.2407 5.41576C16.8798 5.98389 17.2812 6.82192 17.2812 7.875V8.75H20.5625L21.875 22.75H6.125L7.4375 8.75H10.7188ZM12.0312 7.875C12.0312 7.17808 12.2861 6.70361 12.6313 6.39674C12.9886 6.07913 13.4836 5.90625 14 5.90625C14.5164 5.90625 15.0114 6.07913 15.3687 6.39674C15.7139 6.70361 15.9688 7.17808 15.9688 7.875V8.75H12.0312V7.875ZM10.7188 10.0625V12.6875H12.0312V10.0625H15.9688V12.6875H17.2812V10.0625H19.3673L20.4337 21.4375H7.5663L8.63271 10.0625H10.7188Z" fill="currentColor" />
  </svg>
)

