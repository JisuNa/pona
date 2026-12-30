'use server'

import { cookies } from 'next/headers'
import { redirect } from 'next/navigation'
import { postLogin, postMember } from './api'
import { ACCESS_COOKIE, REFRESH_COOKIE, REFRESH_MAX_AGE, tokenCookie } from './session'

export type AuthResult = { error?: string; created?: boolean }

const ERRORS: Record<string, string> = {
  INVALID_CREDENTIALS: 'Incorrect email or password.',
  DUPLICATE_EMAIL: 'An account with this email already exists.',
}
const UNAVAILABLE = 'Something went wrong on our side. Please try again later.'

export async function signIn(form: FormData): Promise<AuthResult> {
  const { code, data } = await postLogin(String(form.get('email')), String(form.get('password')))
  if (!data) return { error: code === 'INVALID_INPUT' ? 'Enter your email and password.' : (ERRORS[code] ?? UNAVAILABLE) }
  const store = await cookies()
  store.set(ACCESS_COOKIE, data.accessToken, tokenCookie(data.expiresIn))
  store.set(REFRESH_COOKIE, data.refreshToken, tokenCookie(REFRESH_MAX_AGE))
  return {}
}

export async function signUp(form: FormData): Promise<AuthResult> {
  const { code } = await postMember(String(form.get('name')), String(form.get('email')), String(form.get('password')))
  if (code === 'INVALID_INPUT') {
    return { error: 'Check your details: the name needs a letter or number, the email must be valid, and the password must be 8+ characters (72 bytes at most).' }
  }
  if (code !== '200.1') return { error: ERRORS[code] ?? UNAVAILABLE }
  const { error } = await signIn(form)
  return error ? { created: true, error: "Your account was created, but we couldn't sign you in. Please sign in." } : {}
}

export async function signOut() {
  const store = await cookies()
  store.delete(ACCESS_COOKIE)
  store.delete(REFRESH_COOKIE)
  redirect('/')
}
