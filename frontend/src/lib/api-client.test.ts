import { afterEach, describe, expect, it, vi } from 'vitest'
import { apiRequest } from './api-client'

describe('apiRequest', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('shouldAttachBearerAndRequestIdWhenCallingApi', async () => {
    const fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
      void input
      void init
      return Response.json({
        data: { ok: true },
        message: 'OK',
        statusCode: 200,
      })
    })
    vi.stubGlobal('fetch', fetchMock)

    await apiRequest('/api/v1/leads', {
      tokenUserId: '20000000-0000-0000-0000-000000000003',
      searchParams: { page: 0, limit: 10 },
    })

    const request = fetchMock.mock.calls[0]!
    const headers = request[1]?.headers as Headers
    expect(String(request[0])).toContain('/api/v1/leads?page=0&limit=10')
    expect(headers.get('Authorization')).toBe(
      'Bearer user:20000000-0000-0000-0000-000000000003',
    )
    expect(headers.get('X-Request-Id')).toBeTruthy()
  })
})
