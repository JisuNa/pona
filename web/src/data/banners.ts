// Temporary main-banner data until a banner API exists; same shape the carousel reads.
import { placeholder } from './mock'

type MainBanner = { href: string; desktop: string; mobile: string }

const banner = (label: string, color: string, href: string): MainBanner => ({
  href,
  desktop: placeholder(label, color, 1920, 440),
  mobile: placeholder(label, color, 1170, 1053),
})

export const mainBanners: MainBanner[] = [
  banner('Banner 1', '#c97b93', '/collections/skin_care'),
  banner('Banner 2', '#7b93c9', '/collections/members-deal'),
  banner('Banner 3', '#7bc9a4', '/search'),
]
