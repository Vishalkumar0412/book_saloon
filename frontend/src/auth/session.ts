import { useSyncExternalStore } from 'react'
import { z } from 'zod'

const userSchema = z.object({
  id: z.uuid(),
  // Null for someone who signed up with a mobile number
  fullName: z.string().nullable(),
  email: z.string().nullable(),
  mobileNumber: z.string().nullable(),
  roles: z.array(z.enum(['ADMIN', 'SHOP_OWNER', 'STAFF', 'CUSTOMER'])),
})

/** What every login endpoint returns, and what is saved in the browser. */
export const sessionSchema = z.object({
  accessToken: z.string(),
  refreshToken: z.string(),
  user: userSchema,
})

export type Session = z.infer<typeof sessionSchema>

const STORAGE_KEY = 'booksaloon.session'
const listeners = new Set<() => void>()
let cached: { raw: string | null; session: Session | null } = { raw: null, session: null }

export function getSession(): Session | null {
  const raw = localStorage.getItem(STORAGE_KEY)
  // React needs the same object back while nothing has changed
  if (raw !== cached.raw) {
    cached = { raw, session: parse(raw) }
  }
  return cached.session
}

export function setSession(session: Session | null) {
  if (session) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session))
  } else {
    localStorage.removeItem(STORAGE_KEY)
  }
  listeners.forEach((listener) => listener())
}

/** The logged-in session, or null. Also follows login and logout in other tabs. */
export function useSession() {
  return useSyncExternalStore(subscribe, getSession)
}

function subscribe(listener: () => void) {
  listeners.add(listener)
  window.addEventListener('storage', listener)
  return () => {
    listeners.delete(listener)
    window.removeEventListener('storage', listener)
  }
}

function parse(raw: string | null): Session | null {
  if (!raw) return null
  try {
    return sessionSchema.parse(JSON.parse(raw))
  } catch {
    return null
  }
}
