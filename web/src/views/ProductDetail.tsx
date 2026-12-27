import Link from 'next/link'
import { Icon } from '../components/product/Icon'
import Options from '../components/product/Options'
import { brandHref, noImage, type ProductDetail as Detail } from '../data/catalog'

// Product from the API. It shows only what the API provides; Product.tsx is the mock page.
export default function ProductDetail({ product: p }: { product: Detail }) {
  return (
    <div className="flex flex-col pb-[40px] md:flex-row md:items-start md:gap-[32px]">
      <div className="-mx-[16px] md:w-1/2 md:shrink-0 md:pt-[16px]">
        <img src={p.imageUrl ?? noImage} alt={p.name} width={645} height={775} className="block aspect-square w-full object-cover" />
      </div>
      <div className="flex flex-col pt-[12px] md:min-w-0 md:flex-1 md:pt-[16px]">
        <Link className="inline-flex h-[24px] w-fit items-center text-semantic-text-strong" href={brandHref(p.brandId)}>
          <span className="typo-15-bold underline">{p.brandName}</span>
          <Icon name="chevron-right" size={16} color="var(--color-semantic-fill-strong)" />
        </Link>
        <h1 className="m-0 mt-[4px] typo-20-semibold text-semantic-text-strong">{p.name}</h1>
        <Options groups={p.optionGroups} skus={p.skus} />
        {p.description && (
          <section className="mt-[24px] border-t border-solid border-semantic-divider-thin pt-[20px]">
            <h2 className="m-0 mb-[8px] typo-16-bold text-semantic-text-strong">Description</h2>
            <p className="m-0 typo-16-regular whitespace-pre-line [overflow-wrap:anywhere] text-semantic-text-primary">{p.description}</p>
          </section>
        )}
      </div>
    </div>
  )
}
