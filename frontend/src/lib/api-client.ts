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

type ApiRequestOptions = {
  method?: 'GET' | 'POST' | 'PATCH'
  tokenUserId: string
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

export async function apiRequest<T>(
  path: string,
  { method = 'GET', tokenUserId, body, searchParams }: ApiRequestOptions,
): Promise<T> {
  const url = new URL(path, window.location.origin)
  Object.entries(searchParams ?? {}).forEach(([key, value]) => {
    if (value !== undefined && value !== '') {
      url.searchParams.set(key, String(value))
    }
  })

  const headers = new Headers({
    Accept: 'application/json',
    Authorization: `Bearer user:${tokenUserId}`,
    'X-Request-Id': requestId(),
  })
  if (body !== undefined) {
    headers.set('Content-Type', 'application/json')
  }

  const response = await fetch(url, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  })
  const payload = await response.json().catch(() => null)

  if (!response.ok) {
    const errorBody = payload as ApiErrorBody | null
    throw new ApiError(
      errorBody?.message ?? `Request failed with status ${response.status}`,
      errorBody?.status ?? response.status,
      errorBody?.requestId ?? response.headers.get('X-Request-Id') ?? undefined,
    )
  }

  return (payload as ApiEnvelope<T>).data
}

function requestId() {
  if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) {
    return crypto.randomUUID()
  }
  return `frontend-${Date.now()}-${Math.random().toString(16).slice(2)}`
}
