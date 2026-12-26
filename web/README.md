# Pona web

Storefront UI modelled on the piyonna.com design, kept to the screens the backend APIs cover (products, member auth) plus the customer account pages. Category pages, brand pages, numeric product pages and the category menus read the backend API; everything else is still mock data. Next.js 16 (App Router, Turbopack), React 19, TypeScript, Tailwind CSS v4.

## Run

```sh
npm install
npm run dev        # http://localhost:3000 (pick a port: npm run dev -- -p 5120)
npm run build      # production build + type check
npm start          # serve the build
npm run lint       # oxlint
npx next typegen && npx tsc --noEmit   # type check only (typegen creates the PageProps route types)
```

## Structure

| Path | What |
|---|---|
| `src/app/layout.tsx` | Root layout: `<html>`/`<body>`, Urbanist via `next/font/local`, `globals.css` |
| `src/app/not-found.tsx` | Any URL without a route: renders `Layout` (empty announcement bar) + the 404 view itself, server-rendered with status 404 |
| `src/app/(store)/` | Routes rendered inside the store header/footer (`(store)/layout.tsx` → `components/Layout.tsx`): `/` (main banner only; temporary data in `data/banners.ts` until a banner API exists), `/categories/[id]` and `/brands/[id]` (API products, `?sort=LATEST\|PRICE_ASC\|PRICE_DESC`; both use `components/collection/ProductList.tsx`), `/brands` (all brands from the API), `/collections/[handle]` (mock), `/products/[handle]` (a numeric handle is an API product, any other a mock page), `/search?q=` (mock), `error.tsx` (a page whose API call failed, with retry) and `not-found.tsx` (pages that call `notFound()`). Header/footer links to pages that are not built yet (blogs, policies, about, ...) lead to the 404 page |
| `src/app/api/` | `categories/[id]/products` and `brands/[id]/products`, `GET ?sort=&page=`: further pages of the infinite scroll (`data/productPage.ts`). The browser calls this, never the gateway (no CORS, `API_URL` is server-only) |
| `src/app/(auth)/` | Sign-in routes without header/footer: `/account/login`, `/customer_authentication/login` |
| `src/app/(account)/` | Customer account without the store header/footer (`views/Account.tsx`): `/account` → `/account/orders` (empty state, no order API yet), `/account/profile`. Sign-in state is a placeholder `session` cookie written by Login (`data/session.ts`); signed-out visitors are sent to login |
| `src/views/` | Page components. Route files read `params`/`searchParams` and pass them as props; the brand and category routes also fetch and render their short pages themselves |
| `src/components/` | UI by area (`layout/`, `home/`, `collection/`, `product/`, ...). Files with state, effects or handlers start with `'use client'` |
| `src/data/` | `api.ts`: gateway calls (`API_URL`, default `http://localhost:8000`), server-only; 404 returns null, any other failure throws. `catalog.ts`: API types and helpers shared with client components. `categories.ts`: Categories of the hamburger drawer and the desktop nav, from `GET /categories` (refreshed every 60s), falling back to `navigation.ts` when the API is down. The brand list is also refreshed every 60s. The product APIs do not say which brand a product belongs to, so cards and product pages show none. The API has no images, so its products show a placeholder; prices are KRW. The rest is mock data in euro |

## Styling

- Write Tailwind utilities in JSX. Tokens live in `src/app/globals.css` (`@theme`), not in `tailwind.config`.
- Colors: `text-semantic-text-strong`, `bg-semantic-fill-tertiary`, `border-semantic-border-primary`, `text-semantic-accent-coral-primary`, ... (ZDS semantic colors), and `bg-palette-gray-20` etc. (ZDS palette). The CSS variables are `--color-semantic-*` and `--color-palette-*`.
- Typography: `typo-<size>-<weight>`, e.g. `typo-14-regular`, `md:typo-18-bold`. They replace the theme's `Typo_14_Regular` classes and use the same values (size, line-height, weight, letter-spacing, `!important`). Sizes: 48, 40, 32, 28, 24, 20, 18, 17, 16, 15, 14, 13, 12, 11, 10, 9. Weights: regular, medium, semibold, bold.
- Breakpoints, the same as the theme's: `sm` 640px, `md` 768px, `lg` 1024px, `xl` 1280px, `2xl` 1536px (min-width). The theme also uses `min-[990px]:` and `min-[1025px]:`.
- Font: `font-sans` = Urbanist (`--font-urbanist` from `next/font/local`, files in `public/fonts`).
- Mapping when converting markup: `color-semantic-X` → `text-semantic-X`, `Typo_N_Weight` → `typo-N-weight`. `bg-semantic-*` and `border-semantic-*` keep their names.
- `typo-*` keep the theme's `!important`, so don't override their size, line-height or weight on the same element: pick another `typo-*`.
- The announcement bar varies per route like live (`variantFor` in `components/layout/AnnouncementBar.tsx`); pass `announcement` to `Layout` to force one.
