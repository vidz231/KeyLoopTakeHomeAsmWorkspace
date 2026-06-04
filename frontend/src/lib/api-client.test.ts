import { afterEach, describe, expect, it, vi } from 'vitest'
import { apiRequest, clearCsrfToken } from './api-client'
import { initializeDatadogRum } from './datadog-rum'

describe('apiRequest', () => {
  afterEach(() => {
    clearCsrfToken()
    vi.restoreAllMocks()
  })

  it('shouldAttachCredentialsAndRequestIdWhenCallingApi', async () => {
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
      searchParams: { page: 0, limit: 10 },
    })

    const request = fetchMock.mock.calls[0]!
    const headers = request[1]?.headers as Headers
    expect(String(request[0])).toContain('/api/v1/leads?page=0&limit=10')
    expect(request[1]?.credentials).toBe('include')
    expect(headers.get('Authorization')).toBeNull()
    expect(headers.get('X-Request-Id')).toBeTruthy()
  })

  it('shouldKeepRequestIdHeaderWhenDatadogRumIsEnabled', async () => {
    initializeDatadogRum({
      VITE_DATADOG_APPLICATION_ID: 'rum-app-id',
      VITE_DATADOG_CLIENT_TOKEN: 'rum-client-token',
    }, {
      init: vi.fn(),
      startSessionReplayRecording: vi.fn(),
    }, window.location.origin)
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

    await apiRequest('/api/v1/leads')

    const request = fetchMock.mock.calls[0]!
    const headers = request[1]?.headers as Headers
    expect(headers.get('X-Request-Id')).toBeTruthy()
  })

  it('shouldFetchCsrfAndAttachHeaderWhenMutatingApi', async () => {
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(Response.json({
        data: {
          headerName: 'X-CSRF-TOKEN',
          parameterName: '_csrf',
          token: 'csrf-token',
        },
        message: 'OK',
        statusCode: 200,
      }))
      .mockResolvedValueOnce(Response.json({
        data: { status: 'CONTACTED' },
        message: 'OK',
        statusCode: 200,
      }))
    vi.stubGlobal('fetch', fetchMock)

    await apiRequest('/api/v1/leads/70000000-0000-0000-0000-000000000001/status', {
      method: 'PATCH',
      body: { status: 'CONTACTED' },
    })

    const csrfRequest = fetchMock.mock.calls[0]!
    const mutationRequest = fetchMock.mock.calls[1]!
    const headers = mutationRequest[1]?.headers as Headers
    expect(String(csrfRequest[0])).toContain('/api/v1/auth/csrf')
    expect(mutationRequest[1]?.credentials).toBe('include')
    expect(headers.get('X-CSRF-TOKEN')).toBe('csrf-token')
    expect(headers.get('Content-Type')).toBe('application/json')
  })
})
