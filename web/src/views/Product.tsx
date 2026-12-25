import { Fragment } from 'react'
import { getProduct } from '../data/products'
import { MemberDealTimer } from '../components/product/Countdown'
import Gallery from '../components/product/Gallery'
import Details from '../components/product/Details'
import { Banner, BrandWall, InfoDrawer, ProductCarousel } from '../components/product/Sections'
import Reviews from '../components/product/Reviews'
import '../components/product/product.css'

// Rendered per request (dynamic route), so the countdowns get the server's clock as their first value.
const nowSeconds = () => Math.floor(Date.now() / 1000)

export default function Product({ handle }: { handle: string }) {
  const p = getProduct(handle)
  const serverNow = nowSeconds()
  return (
    <Fragment key={handle}>
      <div className="flex flex-col md:flex-row md:items-start md:gap-[32px]">
        <div className="-mx-[16px] md:w-1/2 md:shrink-0">
          <div className="md:pt-[16px]">
            <Gallery p={p} />
          </div>
          {p.memberDeal && <MemberDealTimer {...p.memberDeal} serverNow={serverNow} />}
        </div>
        <div className="md:flex-1 md:min-w-0">
          <Details p={p} serverNow={serverNow} />
        </div>
      </div>
      <InfoDrawer id="description-drawer" title="Description" html={p.descriptionHtml} first />
      <InfoDrawer id="usage-tips-drawer" title="Usage Tips" html={p.usageHtml} />
      <InfoDrawer id="ingredients-drawer" title="Ingredients" html={p.ingredientsHtml} />
      <Reviews p={p} />
      {p.banner && <Banner banner={p.banner} />}
      <BrandWall />
      {p.carousels.map((c) => (
        <ProductCarousel key={c.title} {...c} />
      ))}
      <div className="h-[20px]"></div>
    </Fragment>
  )
}
