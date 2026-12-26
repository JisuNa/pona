'use client'

// A store page failed to load, e.g. the API is down. The store layout stays around it.
export default function StoreError({ retry }: { retry: () => void }) {
  return (
    <div role="alert" className="flex flex-col items-center py-[80px] text-center">
      <p className="typo-16-semibold text-semantic-text-primary">Something went wrong</p>
      <p className="mt-[10px] typo-16-regular text-semantic-text-tertiary">We could not load this page. Please try again.</p>
      <button type="button" onClick={() => retry()} className="mt-[40px] cursor-pointer bg-black px-[24px] py-[16px] typo-16-bold text-semantic-text-strong-inverse">
        Try again
      </button>
    </div>
  )
}
