// Navigation, drawer and footer data. Structure follows the reference theme; company details are placeholders.
import { placeholder } from './mock'

export type NavItem = { title: string; href: string }
export type CategoryGroup = { label?: string; items: NavItem[] }
export type Category = NavItem & { handle: string; groups: CategoryGroup[] }

export const announcement = {
  icon: `data:image/svg+xml,${encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"><path fill="#b0679b" d="M21 16v-2l-8-5V3.5a1.5 1.5 0 0 0-3 0V9l-8 5v2l8-2.5V19l-2 1.5V22l3.5-1 3.5 1v-1.5L13 19v-5.5z"/></svg>')}`,
  text: 'Ships directly from Korea',
}

export const cartCoupon = { text: 'Up to 10% off', code: 'SAMPLE10' }

export const loginHref = '/customer_authentication/login?return_to=%2F&locale=en&ui_hint=full'

export const drawerAccount: (NavItem & { icon: 'account' | 'truck' | 'membership'; badge?: string })[] = [
  { title: 'Sign In', href: loginHref, icon: 'account' },
  { title: 'Orders', href: '/account/orders', icon: 'truck' },
  { title: 'Membership', href: '/pages/membership-intro', icon: 'membership', badge: 'N' },
]

export const membership: NavItem = { title: 'Membership', href: '/pages/membership-intro' }

// Drawer sections rendered between 'Account' and 'Categories'; the desktop nav row lists the same links.
export const drawerSections: { label: string; items: NavItem[] }[] = [
  {
    label: 'Offers',
    items: [
      { title: 'Holiday Specials', href: '/collections/26-piyonna-holiday' },
      { title: 'Member Deals', href: '/collections/members-deal' },
      { title: 'Flash Sale', href: '/collections/unbeatable-prices' },
      { title: 'Beauty Giveaway', href: '/collections/bf-giveaway-26' },
    ],
  },
  { label: 'Discover', items: [{ title: 'Only at Piyonna', href: '/collections/exclusive' }] },
  { label: 'Brands', items: [{ title: 'Brands A-Z', href: '/pages/brand' }] },
]

export const blog: NavItem = { title: 'Blog', href: '/blogs/article' }

export const drawerMore: NavItem[] = [blog, { title: 'Affiliate Program', href: '/pages/affiliate-program' }]

// The desktop mega menu shows each category's first group.
export const categories: Category[] = [
  {
    handle: 'skin_care',
    title: 'Face Care',
    href: '/collections/skin_care',
    groups: [
      {
        label: 'Product Type',
        items: [
          { title: 'Cleanser', href: '/collections/skin_care?filter.p.m.custom.category_depth_2=cleansing' },
          { title: 'Toner', href: '/collections/skin_care?filter.p.m.custom.category_depth_2=skin_toner' },
          { title: 'Serum', href: '/collections/skin_care?filter.p.m.custom.category_depth_2=essence_serum_ampoule' },
          { title: 'Cream', href: '/collections/skin_care?filter.p.m.custom.category_depth_2=cream' },
          { title: 'Lotion', href: '/collections/skin_care?filter.p.m.custom.category_depth_2=lotion_emulsion' },
          { title: 'Face Oil', href: '/collections/skin_care?filter.p.m.custom.category_depth_2=face_oil' },
          { title: 'Eye Care', href: '/collections/skin_care?filter.p.m.custom.category_depth_2=eye_care' },
          { title: 'Skincare Set', href: '/collections/skin_care?filter.p.m.custom.category_depth_2=skincare_set' },
          { title: 'Beauty Devices', href: '/collections/skin_care?filter.p.m.custom.category_depth_2=beauty_device' },
        ],
      },
      {
        label: 'Needs',
        items: [
          { title: 'Anti-Blemish', href: '/collections/skin_care?filter.p.m.custom.skin_concerns=acne_breakouts' },
          { title: 'Anti-Aging', href: '/collections/skin_care?filter.p.m.custom.skin_concerns=anti_aging' },
          { title: 'Hydration', href: '/collections/skin_care?filter.p.m.custom.skin_concerns=dryness_dehydration' },
          { title: 'Anti-Dark Spots', href: '/collections/skin_care?filter.p.m.custom.skin_concerns=brightening' },
          { title: 'Anti-Redness', href: '/collections/skin_care?filter.p.m.custom.skin_concerns=redness' },
        ],
      },
    ],
  },
  {
    handle: 'mask_pack',
    title: 'Face Mask',
    href: '/collections/mask_pack',
    groups: [
      {
        items: [
          { title: 'Sheet Mask', href: '/collections/mask_pack?filter.p.m.custom.category_depth_2=sheet_mask' },
          { title: 'Partial Mask', href: '/collections/mask_pack?filter.p.m.custom.category_depth_2=partial_mask' },
          { title: 'Wash Off Mask', href: '/collections/mask_pack?filter.p.m.custom.category_depth_2=wash_off_pack' },
          { title: 'Peel Off Mask', href: '/collections/mask_pack?filter.p.m.custom.category_depth_2=peel_off_modeling_pack' },
          { title: 'Sleeping Pack', href: '/collections/mask_pack?filter.p.m.custom.category_depth_2=sleeping_pack' },
          { title: 'Patch', href: '/collections/mask_pack?filter.p.m.custom.category_depth_2=patch' },
          { title: 'Nose Pack', href: '/collections/mask_pack?filter.p.m.custom.category_depth_2=nose_pack' },
        ],
      },
    ],
  },
  {
    handle: 'sun_care',
    title: 'Sun Care',
    href: '/collections/sun_care',
    groups: [
      {
        items: [
          { title: 'Sun Lotion', href: '/collections/sun_care?filter.p.m.custom.category_depth_2=sunscreen_lotion' },
          { title: 'Sun Stick', href: '/collections/sun_care?filter.p.m.custom.category_depth_2=sun_stick' },
          { title: 'Sun Cushion', href: '/collections/sun_care?filter.p.m.custom.category_depth_2=sun_cushion_compact' },
          { title: 'After Sun', href: '/collections/sun_care?filter.p.m.custom.category_depth_2=after_sun' },
        ],
      },
    ],
  },
  {
    handle: 'makeup',
    title: 'Makeup',
    href: '/collections/makeup',
    groups: [
      {
        items: [
          { title: 'Base Makeup', href: '/collections/makeup?filter.p.m.custom.category_depth_2=base_makeup' },
          { title: 'Eye Makeup', href: '/collections/makeup?filter.p.m.custom.category_depth_2=eye_makeup' },
          { title: 'Lip Makeup', href: '/collections/makeup?filter.p.m.custom.category_depth_2=lip_makeup' },
          { title: 'Nail', href: '/collections/makeup?filter.p.m.custom.category_depth_2=nail' },
          { title: 'Blush & Contour', href: '/collections/makeup?filter.p.m.custom.category_depth_2=cheek' },
          { title: 'Beauty Tools', href: '/collections/makeup?filter.p.m.custom.category_depth_2=beauty_tools' },
        ],
      },
    ],
  },
  {
    handle: 'hair_body_care',
    title: 'Hair & Body Care',
    href: '/collections/hair_body_care',
    groups: [
      {
        items: [
          { title: 'Body Care', href: '/collections/hair_body_care?filter.p.m.custom.category_depth_2=body_care' },
          { title: 'Hair Care', href: '/collections/hair_body_care?filter.p.m.custom.category_depth_2=hair_care' },
        ],
      },
    ],
  },
]

export const footerMenus: { group: string; title: string; items: NavItem[] }[] = [
  {
    group: 'policies',
    title: 'Policies',
    items: [
      { title: 'Terms & Conditions', href: '/policies/terms-of-service' },
      { title: 'Privacy & Policy', href: '/policies/privacy-policy' },
      { title: 'Cookie Policy', href: '/pages/cookie-policy' },
      { title: 'Shipping Policy', href: '/policies/shipping-policy' },
      { title: 'Return Policy', href: '/policies/refund-policy' },
    ],
  },
  {
    group: 'help',
    title: 'Help',
    items: [
      { title: 'Customer Service', href: '/blogs/notice' },
      { title: 'Return Center', href: '/pages/return-center' },
    ],
  },
  { group: 'company', title: 'Company', items: [{ title: 'About Piyonna', href: '/pages/about-us' }] },
]

export const trustpilotHref = 'https://www.trustpilot.com/'

export const social = {
  instagram: 'https://www.instagram.com/',
  tiktok: 'https://www.tiktok.com/',
}

export const contact = {
  logo: placeholder('Company', '#999999', 86, 18),
  company: 'CEO. Sample Name | Business Registration No. 000-00-00000 | Sample Address | support@example.com',
  hostingLabel: 'Hosting & Payment Service Provider Sample Company',
  hosting: 'CEO. Sample Name | Business Registration No. 000000000 | Sample Address',
  law: 'All transactions and use of this website are governed by the laws of the Republic of Korea.',
  copyright: 'Copyright © 2026 Sample Company. All rights reserved.',
}

