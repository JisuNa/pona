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

// Wordmark set in the site font (Urbanist), scaled by the svg's height.
export const Logo = ({ className }: { className: string }) => (
  <svg className={className} xmlns="http://www.w3.org/2000/svg" width="47" height="20" viewBox="0 0 47 20" fill="black" aria-hidden="true">
    {/* "!": the login and account pages force their own font on every descendant. */}
    <text className="font-sans!" y="16" fontSize="21" fontWeight="800" textLength="47" lengthAdjust="spacingAndGlyphs">
      Pona
    </text>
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

