import Link from 'next/link'
import ProductCard from '../components/ProductCard'
import { notFoundProducts } from '../data/search'

// Live main-404 section (page-404): title, text and "Continue shopping" button, one viewport tall under the header,
// followed by the "Discover something new" product row.
export default function NotFound() {
  return (
    <>
      <div className="h-[calc(100vh-var(--header-height,0px))] pt-[40px]">
        <div className="flex flex-col items-center text-center">
          <h1 className="m-0 typo-16-semibold text-semantic-text-primary">Page not found</h1>
          <p className="mt-[10px] typo-16-regular text-semantic-text-tertiary">This page no longer exists or may have been moved.</p>
          <Link href="/collections/all" className="mt-[40px] grid px-[24px] py-[16px] typo-16-bold text-semantic-text-strong-inverse bg-black no-underline">
            Continue shopping
          </Link>
        </div>
      </div>
      <div className="py-[33.6px] min-[990px]:py-[48px]">
        <p className="text-[24px] leading-[24px] text-[rgba(0,0,0,0.81)]">Discover something new</p>
        <div className="grid grid-cols-2 gap-x-[2px] gap-y-[12px] md:grid-cols-4 md:gap-y-[24px]">
          {notFoundProducts.map((p) => (
            <ProductCard key={p.id} product={p} infoClass="pl-[14px] pr-[10px]" />
          ))}
        </div>
      </div>
    </>
  )
}
