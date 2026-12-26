import type { Metadata } from 'next'
import localFont from 'next/font/local'
import type { ReactNode } from 'react'
import './globals.css'

// preload off: 18 faces would all be preloaded.
const urbanist = localFont({
  variable: '--font-urbanist',
  preload: false,
  src: [
    { path: '../../public/fonts/Urbanist-Thin.ttf', weight: '100', style: 'normal' },
    { path: '../../public/fonts/Urbanist-ThinItalic.ttf', weight: '100', style: 'italic' },
    { path: '../../public/fonts/Urbanist-ExtraLight.ttf', weight: '200', style: 'normal' },
    { path: '../../public/fonts/Urbanist-ExtraLightItalic.ttf', weight: '200', style: 'italic' },
    { path: '../../public/fonts/Urbanist-Light.ttf', weight: '300', style: 'normal' },
    { path: '../../public/fonts/Urbanist-LightItalic.ttf', weight: '300', style: 'italic' },
    { path: '../../public/fonts/Urbanist-Regular.ttf', weight: '400', style: 'normal' },
    { path: '../../public/fonts/Urbanist-Italic.ttf', weight: '400', style: 'italic' },
    { path: '../../public/fonts/Urbanist-Medium.ttf', weight: '500', style: 'normal' },
    { path: '../../public/fonts/Urbanist-MediumItalic.ttf', weight: '500', style: 'italic' },
    { path: '../../public/fonts/Urbanist-SemiBold.ttf', weight: '600', style: 'normal' },
    { path: '../../public/fonts/Urbanist-SemiBoldItalic.ttf', weight: '600', style: 'italic' },
    { path: '../../public/fonts/Urbanist-Bold.ttf', weight: '700', style: 'normal' },
    { path: '../../public/fonts/Urbanist-BoldItalic.ttf', weight: '700', style: 'italic' },
    { path: '../../public/fonts/Urbanist-ExtraBold.ttf', weight: '800', style: 'normal' },
    { path: '../../public/fonts/Urbanist-ExtraBoldItalic.ttf', weight: '800', style: 'italic' },
    { path: '../../public/fonts/Urbanist-Black.ttf', weight: '900', style: 'normal' },
    { path: '../../public/fonts/Urbanist-BlackItalic.ttf', weight: '900', style: 'italic' },
  ],
})

export const metadata: Metadata = {
  title: 'Piyonna | Authentic K-beauty',
}

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="en" className={urbanist.variable} data-scroll-behavior="smooth">
      <body>{children}</body>
    </html>
  )
}
