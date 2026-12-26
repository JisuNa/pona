# Pona web

Storefront UI modelled on the piyonna.com design, kept to the screens the backend APIs cover (products, member auth) plus the customer account pages. Data is still mock until the API is wired in. Next.js 16 (App Router, Turbopack), React 19, TypeScript, Tailwind CSS v4.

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
| `src/app/(store)/` | Routes rendered inside the store header/footer (`(store)/layout.tsx` → `components/Layout.tsx`): `/` (main banner only; temporary data in `data/banners.ts` until a banner API exists), `/collections/[handle]`, `/products/[handle]`, `/search?q=` and `not-found.tsx` (pages that call `notFound()`). Header/footer links to pages that are not built yet (blogs, policies, about, ...) lead to the 404 page |
| `src/app/(auth)/` | Sign-in routes without header/footer: `/account/login`, `/customer_authentication/login` |
| `src/app/(account)/` | Customer account without the store header/footer (`views/Account.tsx`): `/account` → `/account/orders` (empty state, no order API yet), `/account/profile`. Sign-in state is a placeholder `session` cookie written by Login (`data/session.ts`); signed-out visitors are sent to login |
| `src/views/` | Page components. Route files stay thin: they read `params`/`searchParams` and pass them as props |
| `src/components/` | UI by area (`layout/`, `home/`, `collection/`, `product/`, ...). Files with state, effects or handlers start with `'use client'` |
| `src/data/` | Mock data (to be replaced by the product/member APIs). `categories.ts` is live: the hamburger drawer's Categories come from `GET /categories` on the gateway (`API_URL`, default `http://localhost:8000`), refreshed every 60s |

## Styling

- Write Tailwind utilities in JSX. Tokens live in `src/app/globals.css` (`@theme`), not in `tailwind.config`.
- Colors: `text-semantic-text-strong`, `bg-semantic-fill-tertiary`, `border-semantic-border-primary`, `text-semantic-accent-coral-primary`, ... (ZDS semantic colors), and `bg-palette-gray-20` etc. (ZDS palette). The CSS variables are `--color-semantic-*` and `--color-palette-*`.
- Typography: `typo-<size>-<weight>`, e.g. `typo-14-regular`, `md:typo-18-bold`. They replace the theme's `Typo_14_Regular` classes and use the same values (size, line-height, weight, letter-spacing, `!important`). Sizes: 48, 40, 32, 28, 24, 20, 18, 17, 16, 15, 14, 13, 12, 11, 10, 9. Weights: regular, medium, semibold, bold.
- Breakpoints, the same as the theme's: `sm` 640px, `md` 768px, `lg` 1024px, `xl` 1280px, `2xl` 1536px (min-width). The theme also uses `min-[990px]:` and `min-[1025px]:`.
- Font: `font-sans` = Urbanist (`--font-urbanist` from `next/font/local`, files in `public/fonts`).
- Mapping when converting markup: `color-semantic-X` → `text-semantic-X`, `Typo_N_Weight` → `typo-N-weight`. `bg-semantic-*` and `border-semantic-*` keep their names.
- `typo-*` keep the theme's `!important`, so don't override their size, line-height or weight on the same element: pick another `typo-*`.
- The announcement bar varies per route like live (`variantFor` in `components/layout/AnnouncementBar.tsx`); pass `announcement` to `Layout` to force one.
