import type { ApiErrorBody } from './types'

const baseUrl = (import.meta.env.VITE_API_URL ?? 'http://localhost:8080').replace(/\/$/, '')
const storageKey = 'catalog.credentials'

let credentials: string | null = sessionStorage.getItem(storageKey)

export class ApiError extends Error {
  status: number
  fieldErrors: Record<string, string>

  constructor(status: number, message: string, fieldErrors?: Record<string, string> | null) {
    super(message)
    this.status = status
    this.fieldErrors = fieldErrors ?? {}
  }
}

export function setCredentials(username: string, password: string) {
  credentials = btoa(String.fromCharCode(...new TextEncoder().encode(`${username}:${password}`)))
  sessionStorage.setItem(storageKey, credentials)
}

export function clearCredentials() {
  credentials = null
  sessionStorage.removeItem(storageKey)
}

export function hasCredentials() {
  return credentials !== null
}

export async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = new Headers(options.headers)

  if (options.body) headers.set('Content-Type', 'application/json')
  if (credentials) headers.set('Authorization', `Basic ${credentials}`)

  let response: Response

  try {
    response = await fetch(`${baseUrl}${path}`, { ...options, headers })
  } catch {
    throw new ApiError(0, 'Não foi possível conectar à API. Verifique se o backend está rodando.')
  }

  if (response.status === 204) return undefined as T

  const body = await response.json().catch(() => null)

  if (!response.ok) {
    const error = body as ApiErrorBody | null
    throw new ApiError(response.status, error?.message ?? 'Algo deu errado, tente novamente.', error?.fieldErrors)
  }

  return body as T
}
