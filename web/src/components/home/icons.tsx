import type { ReactNode } from 'react'

// Theme's svg-wrapper snippet: a fixed-size box, the svg fills it and takes the wrapper's color.
export function SvgWrapper({ size, color, children }: { size: number; color?: string; children: ReactNode }) {
  return (
    <span
      className="inline-flex items-center justify-center pointer-events-none [&>svg]:size-full"
      style={{ width: size, minWidth: size, height: size, minHeight: size, color }}
      aria-hidden="true"
    >
      {children}
    </span>
  )
}

export const ChevronLeft = () => (
  <SvgWrapper size={24} color="var(--color-semantic-icon-teritary)">
    <svg xmlns="http://www.w3.org/2000/svg" width="28" height="28" viewBox="0 0 28 28" fill="none">
      <path fillRule="evenodd" clipRule="evenodd" d="M17.0363 5.66113L17.9644 6.58921L10.5534 14.0002L17.9644 21.4111L17.0363 22.3392L8.69727 14.0002L17.0363 5.66113Z" fill="currentColor" />
    </svg>
  </SvgWrapper>
)

export const ChevronRight = ({ size = 24, color = 'var(--color-semantic-icon-teritary)' }: { size?: number; color?: string }) => (
  <SvgWrapper size={size} color={color || undefined}>
    <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 20 20" fill="none">
      <path fillRule="evenodd" clipRule="evenodd" d="M7.83139 4.04395L7.16847 4.70686L12.462 10.0004L7.16847 15.2939L7.83139 15.9569L13.7878 10.0004L7.83139 4.04395Z" fill="currentColor" />
    </svg>
  </SvgWrapper>
)

// Shared desktop (lg) prev/next buttons and edge fades of the product carousels (theme's *__nav / *__gradient rules).
export const NAV = 'hidden lg:flex lg:items-center lg:justify-center lg:absolute lg:top-1/2 lg:-translate-y-1/2 lg:z-[3] lg:size-[34px] lg:p-0 lg:rounded-[10px] lg:border lg:border-solid lg:border-semantic-border-secondary lg:bg-semantic-background-elevated lg:shadow-[0_2px_6px_0_rgba(0,0,0,0.05)] lg:cursor-pointer lg:text-palette-gray-800 lg:transition-opacity lg:duration-300 lg:ease-[ease]'
export const NAV_HIDDEN = 'lg:opacity-0 lg:pointer-events-none'
export const GRADIENT = 'hidden lg:block lg:absolute lg:top-0 lg:bottom-0 lg:w-16 lg:z-[2] lg:pointer-events-none lg:transition-opacity lg:duration-300 lg:ease-[ease]'
export const GRADIENT_LEFT = 'lg:bg-[linear-gradient(270deg,rgba(255,255,255,0)_0%,rgba(255,255,255,0.7)_50%,#fff_100%)]'
export const GRADIENT_RIGHT = 'lg:bg-[linear-gradient(270deg,#fff_0%,rgba(255,255,255,0.7)_50%,rgba(255,255,255,0)_100%)]'
export const NO_SCROLLBAR = '[scrollbar-width:none] [&::-webkit-scrollbar]:hidden'
