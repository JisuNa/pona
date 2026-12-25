import type { LandingSection } from '../../data/collections'
import ProductCarousel from './ProductCarousel'

// Theme sections above the product grid on campaign collections.
export default function Landing({ sections }: { sections: LandingSection[] }) {
  return sections.map((s, i) => {
    switch (s.type) {
      case 'promotion':
        return (
          <section key={i} className="relative mx-[calc(50%-50vw)] h-[440px] overflow-hidden">
            <picture>
              <source media="(min-width: 768px)" srcSet={s.pc} />
              <img src={s.mo} alt="" className="absolute inset-0 h-full w-full object-cover" />
            </picture>
            <div className="absolute inset-0 bg-[linear-gradient(180deg,rgba(0,0,0,0)_0%,rgba(0,0,0,0.1)_100%)]"></div>
            <div className="absolute inset-0 mx-auto flex max-w-[853px] flex-col items-start justify-end px-4 pb-8">
              <h2 className="typo-28-bold line-clamp-2 break-words text-white md:typo-40-bold">
                {s.title.map((line) => (
                  <span key={line} className="block">{line}</span>
                ))}
              </h2>
              <p className="typo-18-semibold mt-2 line-clamp-2 break-words text-white">{s.subtitle}</p>
            </div>
          </section>
        )
      case 'summary':
        return (
          <section key={i} className="py-[50px] text-center">
            <div className="mb-3 flex justify-center">
              <span className="typo-11-semibold inline-flex h-6 items-center gap-[3px] rounded-[2px] bg-[#f9ebf3] px-2">
                <span className="text-[#d190bc]">#</span>
                <span className="text-[#5d2349]">{s.tag}</span>
              </span>
            </div>
            <h3 className="typo-20-semibold mt-4 text-semantic-text-primary">{s.title}</h3>
            <p className="typo-15-medium mt-3 text-semantic-text-primary">{s.text}</p>
          </section>
        )
      case 'image':
        return (
          <section key={i} className="-mx-4 pb-[50px]">
            <picture>
              <source media="(min-width: 768px)" srcSet={s.pc} />
              <img src={s.mo} alt="" loading="lazy" decoding="async" className="block h-full w-full object-cover" />
            </picture>
          </section>
        )
      case 'carousel':
        return <ProductCarousel key={i} products={s.products} />
    }
  })
}
