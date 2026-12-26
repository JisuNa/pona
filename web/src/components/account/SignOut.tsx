'use client'

import type { ReactNode } from 'react'
import { useRouter } from 'next/navigation'

// Deletes the placeholder session cookie (data/session.ts) and goes home.
export default function SignOut({ className, children }: { className: string; children: ReactNode }) {
  const router = useRouter()
  return (
    <button
      type="button"
      className={className}
      onClick={() => {
        document.cookie = 'session=; path=/; max-age=0'
        router.push('/')
      }}
    >
      {children}
    </button>
  )
}
