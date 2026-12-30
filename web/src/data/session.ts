import { cookies } from 'next/headers'
import { redirect } from 'next/navigation'
import { fetchMember } from './api'
import { loginHref } from './navigation'

export type Session = { name: string; email: string }

export const ACCESS_COOKIE = 'access_token'
export const REFRESH_COOKIE = 'refresh_token'
// The backend's default refresh token lifetime (the API doesn't return it). A token that expires earlier is rejected on refresh.
export const REFRESH_MAX_AGE = 14 * 24 * 60 * 60

export const tokenCookie = (maxAge: number) =>
  ({ httpOnly: true, sameSite: 'lax', secure: process.env.NODE_ENV === 'production', path: '/', maxAge }) as const

// The signed-in member. Signed-out visitors go to login; a gateway failure throws (error.tsx).
export async function getSession(): Promise<Session> {
  const store = await cookies()
  // Sign-out deletes both cookies, but a refresh still in flight can put the access token back: without a refresh token, it doesn't count.
  if (!store.get(REFRESH_COOKIE)?.value) redirect(loginHref)
  const accessToken = store.get(ACCESS_COOKIE)?.value
  // proxy.ts leaves only the refresh token when the gateway could not answer.
  if (!accessToken) throw new Error('Token refresh failed')
  const member = await fetchMember(accessToken)
  if (!member) redirect(loginHref)
  return { name: member.name, email: member.email }
}
