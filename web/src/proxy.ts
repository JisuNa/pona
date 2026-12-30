import { NextResponse, type NextRequest } from 'next/server'
import { postRefresh } from './data/api'
import { loginHref } from './data/navigation'
import { ACCESS_COOKIE, REFRESH_COOKIE, tokenCookie } from './data/session'

// Renews an expired access token before an account page renders: pages can read cookies but not write them.
// The access cookie expires with its token, so a missing cookie means it is time to refresh.
export async function proxy(request: NextRequest) {
  const refreshToken = request.cookies.get(REFRESH_COOKIE)?.value
  if (request.method !== 'GET' || request.cookies.get(ACCESS_COOKIE)?.value || !refreshToken) return NextResponse.next()

  const { code, data } = await postRefresh(refreshToken)
  if (data) {
    const response = NextResponse.next()
    response.cookies.set(ACCESS_COOKIE, data.accessToken, tokenCookie(data.expiresIn))
    return response
  }
  if (code === 'INVALID_REFRESH_TOKEN' || code === 'INVALID_INPUT') {
    const response = NextResponse.redirect(new URL(loginHref, request.url))
    response.cookies.delete(ACCESS_COOKIE)
    response.cookies.delete(REFRESH_COOKIE)
    return response
  }
  return NextResponse.next()
}

export const config = { matcher: '/account/((?!login$).*)' }
