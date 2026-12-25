'use client'

import type { ReactNode, RefObject } from 'react'
import { Icon } from './Icon'

// `button`: position and size of the header button; `back` puts a back arrow on the left instead of the X.
type DrawerProps = Props & { back?: boolean; button?: string }
type Props = { ref: RefObject<HTMLDialogElement | null>; id: string; title?: string; children: ReactNode }

const motion =
  'transition-[translate,opacity,display,overlay] transition-discrete duration-[320ms] ease-[cubic-bezier(0.32,0.72,0,1)] motion-reduce:transition-none ' +
  'backdrop:bg-black/50 backdrop:opacity-0 open:backdrop:opacity-100 starting:open:backdrop:opacity-0 backdrop:transition-[opacity,display,overlay] backdrop:transition-discrete backdrop:duration-[320ms]'

// On mousedown, not click: a text selection dragged out of the panel must not close it.
const closeOnBackdrop = (e: React.MouseEvent<HTMLDialogElement>) => e.target === e.currentTarget && e.currentTarget.close()

// Full-height panel sliding in from the right (480px from md up). Without a title only the close button row is shown.
export function Drawer({ ref, id, title, children, back, button = back ? 'left-0 top-[6px] size-[40px]' : 'right-0 top-[4px] size-[44px]' }: DrawerProps) {
  return (
    <dialog
      ref={ref}
      id={id}
      className={`m-0 ml-auto p-0 border-none w-full max-w-full h-full max-h-[100dvh] md:max-w-[480px] overflow-hidden bg-semantic-background-surface translate-x-[100%] open:translate-x-[0px] starting:open:translate-x-[100%] ${motion}`}
      {...(title ? { 'aria-labelledby': `${id}-title` } : { 'aria-label': 'Product images' })}
      onMouseDown={closeOnBackdrop}
    >
      <div className="flex flex-col h-full overflow-hidden">
        <div className="relative shrink-0 flex items-center justify-center px-[16px] h-[52px]">
          {title && <h2 id={`${id}-title`} className="m-0 typo-18-bold text-semantic-text-strong">{title}</h2>}
          <button type="button" className={`absolute flex items-center justify-center ${button}`} aria-label={back ? 'Back' : 'Close'} onClick={() => ref.current?.close()}>
            <Icon name={back ? 'chevron-left' : 'close'} size={28} color="var(--color-semantic-icon-primary)" />
          </button>
        </div>
        {children}
      </div>
    </dialog>
  )
}

// Bottom sheet on mobile, centered 390px modal from md up.
export function Sheet({ ref, id, title, children }: Props) {
  return (
    <dialog
      ref={ref}
      id={id}
      className={`fixed top-auto bottom-0 inset-x-0 m-0 mt-auto p-0 border-none w-full max-w-full max-h-[85dvh] overflow-hidden rounded-t-[12px] bg-semantic-background-surface md:inset-0 md:m-auto md:h-fit md:w-[calc(100vw-32px)] md:max-w-[390px] md:rounded-[12px] md:shadow-[0_18px_56px_rgba(0,0,0,0.24)] max-md:translate-y-[100%] max-md:open:translate-y-[0px] max-md:starting:open:translate-y-[100%] md:opacity-0 md:open:opacity-100 md:starting:open:opacity-0 ${motion}`}
      aria-labelledby={`${id}-title`}
      onMouseDown={closeOnBackdrop}
    >
      <div className="max-h-[85dvh] overflow-y-auto pt-[24px]">
        <div className="relative flex h-[28px] items-center justify-center">
          <h2 id={`${id}-title`} className="m-0 text-center typo-18-bold text-semantic-text-primary">{title}</h2>
          <button type="button" className="absolute right-[12px] top-[-4px] flex size-[36px] items-center justify-center" aria-label="Close" onClick={() => ref.current?.close()}>
            <Icon name="close" size={28} color="var(--color-semantic-text-primary)" />
          </button>
        </div>
        <div className="px-[20px] pt-[24px] pb-[32px] typo-16-regular text-semantic-text-strong">{children}</div>
      </div>
    </dialog>
  )
}

// Bottom sheet with a drag handle and no title. From md up it lines up with the 480px drawer it opens over.
export function HandleSheet({ ref, label, children }: Pick<Props, 'ref' | 'children'> & { label: string }) {
  return (
    <dialog
      ref={ref}
      aria-label={label}
      className={`fixed top-auto bottom-0 left-0 right-0 md:left-auto m-0 p-0 border-none w-full max-w-full md:max-w-[480px] overflow-hidden rounded-t-[16px] bg-semantic-background-surface translate-y-[100%] open:translate-y-[0px] starting:open:translate-y-[100%] ${motion}`}
      onMouseDown={closeOnBackdrop}
    >
      <div className="flow-root pb-[env(safe-area-inset-bottom,0px)]">
        <div className="w-[36px] h-[4px] mt-[12px] mx-auto mb-[8px] rounded-[2px] bg-[#d9d9d9]"></div>
        {children}
      </div>
    </dialog>
  )
}
