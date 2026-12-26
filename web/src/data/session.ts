import { cookies } from 'next/headers'
import { redirect } from 'next/navigation'
import { loginHref } from './navigation'

export type Session = { name: string; email: string }

// Placeholder sign-in state until the member API is wired in: Login writes the 'session' cookie, sign-out deletes it.
// Signed-out visitors go to login, like live /account.
export async function getSession(): Promise<Session> {
  const value = (await cookies()).get('session')?.value
  try {
    const s = value ? JSON.parse(value) : null
    if (typeof s?.name === 'string' && typeof s?.email === 'string') return s
  } catch {}
  redirect(loginHref)
}
