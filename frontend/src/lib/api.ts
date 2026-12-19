import { z } from 'zod'
import { getSession, sessionSchema, setSession } from '../auth/session'
import { env } from './env'

/** The format of every backend response. */
const envelopeSchema = z.object({
  isSuccess: z.boolean(),
  message: z.string(),
  data: z.unknown(),
})

const fieldErrorsSchema = z.record(z.string(), z.string())

export class ApiError extends Error {
  /** HTTP status, or 0 if the server could not be reached. */
  readonly status: number
  /** Validation message for each invalid field. */
  readonly fieldErrors: Record<string, string>

  constructor(status: number, message: string, fieldErrors: Record<string, string> = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  body?: unknown
  /** Set to false for public endpoints such as login. */
  auth?: boolean
}

/** Calls the backend and returns the response's `data`, checked against `schema`. */
export async function api<T>(path: string, schema: z.ZodType<T>, options: RequestOptions = {}): Promise<T> {
  const session = options.auth === false ? null : getSession()
  try {
    return schema.parse(await send(path, options, session?.accessToken))
  } catch (error) {
    if (!session || !isUnauthorized(error)) throw error
    const accessToken = await refreshAccessToken(session.accessToken)
    return schema.parse(await send(path, options, accessToken))
  }
}

async function send(path: string, { method = 'GET', body }: RequestOptions, accessToken?: string) {
  const headers: Record<string, string> = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (accessToken) headers.Authorization = `Bearer ${accessToken}`

  let response: Response
  try {
    response = await fetch(env.VITE_API_URL + path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Please try again.')
  }

  const envelope = envelopeSchema.safeParse(await response.json().catch(() => null))
  if (!envelope.success) {
    throw new ApiError(response.status, 'Unexpected response from the server.')
  }
  const { isSuccess, message, data } = envelope.data
  if (!response.ok || !isSuccess) {
    throw new ApiError(response.status, message, fieldErrorsSchema.safeParse(data).data)
  }
  return data
}

let refreshing: Promise<string> | null = null

/**
 * Each refresh token works only once, and using one twice logs the user out everywhere. So requests
 * in this tab share one refresh, and the lock makes other tabs wait and then reuse its result.
 */
function refreshAccessToken(expiredToken: string): Promise<string> {
  refreshing ??= withLock(() => refresh(expiredToken)).finally(() => {
    refreshing = null
  })
  return refreshing
}

async function refresh(expiredToken: string) {
  const session = getSession()
  if (!session) throw new ApiError(401, 'Please log in again')
  if (session.accessToken !== expiredToken) return session.accessToken

  try {
    const body = { refreshToken: session.refreshToken }
    const fresh = sessionSchema.parse(await send('/auth/refresh', { method: 'POST', body }))
    setSession(fresh)
    return fresh.accessToken
  } catch (error) {
    if (isUnauthorized(error)) setSession(null)
    throw error
  }
}

function withLock(task: () => Promise<string>): Promise<string> {
  // Browsers provide locks only on https and localhost
  return 'locks' in navigator ? navigator.locks.request('booksaloon.refresh', task) : task()
}

function isUnauthorized(error: unknown) {
  return error instanceof ApiError && error.status === 401
}
