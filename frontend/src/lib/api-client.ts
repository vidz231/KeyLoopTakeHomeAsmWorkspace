type ApiEnvelope<T> = {
  data: T
  message: string
  statusCode: number
}

type ApiErrorBody = {
  status?: number
  message?: string
  requestId?: string
}

type CsrfTokenResponse = {
  headerName: string
  token: string
}

type ApiRequestOptions = {
  method?: 'GET' | 'POST' | 'PATCH'
  body?: unknown
  searchParams?: Record<string, string | number | undefined>
}

export class ApiError extends Error {
  readonly status?: number
  readonly requestId?: string

  constructor(message: string, status?: number, requestId?: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.requestId = requestId
  }
}

let csrfToken: CsrfTokenResponse | undefined

export async function apiRequest<T>(
  path: string,
  { method = 'GET', body, searchParams }: ApiRequestOptions = {},
): Promise<T> {
  if (requiresCsrf(method, path)) {
    csrfToken = csrfToken ?? (await fetchCsrfToken())
  }

  const url = new URL(path, window.location.origin)
  Object.entries(searchParams ?? {}).forEach(([key, value]) => {
    if (value !== undefined && value !== '') {
      url.searchParams.set(key, String(value))
    }
  })

  const headers = new Headers({
    Accept: 'application/json',
    'X-Request-Id': requestId(),
  })
  if (csrfToken && requiresCsrf(method, path)) {
    headers.set(csrfToken.headerName, csrfToken.token)
  }
  if (body !== undefined) {
    headers.set('Content-Type', 'application/json')
  }

  const response = await fetch(url, {
    method,
    headers,
    credentials: 'include',
    body: body === undefined ? undefined : JSON.stringify(body),
  })
  const payload = await response.json().catch(() => null)

  if (!response.ok) {
    const error = apiError(response, payload)
    if (error.status === 401 && typeof window !== 'undefined') {
      window.dispatchEvent(new CustomEvent('keyloop:unauthorized'))
    }
    if (error.status === 403 && requiresCsrf(method, path)) {
      csrfToken = undefined
    }
    throw error
  }

  return (payload as ApiEnvelope<T>).data
}

export function clearCsrfToken() {
  csrfToken = undefined
}

async function fetchCsrfToken() {
  const url = new URL('/api/v1/auth/csrf', window.location.origin)
  const response = await fetch(url, {
    headers: new Headers({
      Accept: 'application/json',
      'X-Request-Id': requestId(),
    }),
    credentials: 'include',
  })
  const payload = await response.json().catch(() => null)

  if (!response.ok) {
    throw apiError(response, payload)
  }

  return (payload as ApiEnvelope<CsrfTokenResponse>).data
}

function apiError(response: Response, payload: unknown) {
  const errorBody = payload as ApiErrorBody | null
  return new ApiError(
    errorBody?.message ?? `Request failed with status ${response.status}`,
    errorBody?.status ?? response.status,
    errorBody?.requestId ?? response.headers.get('X-Request-Id') ?? undefined,
  )
}

function requiresCsrf(method: ApiRequestOptions['method'], path: string) {
  return method !== undefined && method !== 'GET' && path !== '/api/v1/auth/csrf'
}

function requestId() {
  if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) {
    return crypto.randomUUID()
  }
  return `frontend-${Date.now()}-${Math.random().toString(16).slice(2)}`
}
