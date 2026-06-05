import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import App from './App'
import { initializeDatadogRum } from '@/lib/datadog-rum'
import { nextLeadFiltersForHeaderSearch } from '@/features/leads/lead-filter-utils'
import {
  envelope,
  leadDetail,
  leadsPage,
  miaManager,
  referenceData,
  summary,
} from '@/test/fixtures'

describe('App auth flow', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('shouldRenderLoginWhenSessionIsMissing', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => errorResponse(401, 'Authentication required')))

    render(<App />)

    expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeInTheDocument()
  })

  it('shouldShowDashboardWhenLoginSucceeds', async () => {
    vi.stubGlobal('fetch', authFetchMock({ initialMeStatus: 401 }))

    render(<App />)

    await userEvent.click(await screen.findByRole('button', { name: 'Sign in' }))

    expect(await screen.findByRole('heading', { name: 'Lead Inbox' })).toBeInTheDocument()
  })

  it('givenDatadogRumConfiguredWhenDashboardLoadsThenAuthFlowStillWorks', async () => {
    initializeDatadogRum({
      VITE_DATADOG_APPLICATION_ID: 'rum-app-id',
      VITE_DATADOG_CLIENT_TOKEN: 'rum-client-token',
    }, {
      init: vi.fn(),
      startSessionReplayRecording: vi.fn(),
    }, window.location.origin)
    vi.stubGlobal('fetch', authFetchMock({ initialMeStatus: 401 }))

    render(<App />)

    await userEvent.click(await screen.findByRole('button', { name: 'Sign in' }))

    expect(await screen.findByRole('heading', { name: 'Lead Inbox' })).toBeInTheDocument()
  })

  it('shouldShowLoginWhenSessionExpires', async () => {
    vi.stubGlobal('fetch', authFetchMock({ initialMeStatus: 200 }))

    render(<App />)

    expect(await screen.findByRole('heading', { name: 'Lead Inbox' })).toBeInTheDocument()

    window.dispatchEvent(new CustomEvent('keyloop:unauthorized'))

    expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeInTheDocument()
  })

  it('shouldShowLoginWhenLogoutCompletes', async () => {
    vi.stubGlobal('fetch', authFetchMock({ initialMeStatus: 200 }))

    render(<App />)

    await userEvent.click(await screen.findByRole('button', { name: 'Sign out' }))

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Sign in' })).toBeInTheDocument()
    })
  })

  it('shouldPreserveFiltersAndResetPageWhenHeaderSearchChanges', () => {
    expect(
      nextLeadFiltersForHeaderSearch(
        {
          page: 3,
          limit: 20,
          status: 'NEW',
          sourceCode: 'WEB',
          campaignId: '60000000-0000-0000-0000-000000000001',
          assignedUserId: '20000000-0000-0000-0000-000000000001',
        },
        'Sam',
      ),
    ).toEqual({
      page: 0,
      limit: 20,
      status: 'NEW',
      sourceCode: 'WEB',
      campaignId: '60000000-0000-0000-0000-000000000001',
      assignedUserId: '20000000-0000-0000-0000-000000000001',
      q: 'Sam',
    })
  })
})

function authFetchMock({ initialMeStatus }: { initialMeStatus: 200 | 401 }) {
  let meCalls = 0
  return vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const url = new URL(String(input), window.location.origin)
    const method = init?.method ?? 'GET'

    if (url.pathname === '/api/v1/me') {
      meCalls += 1
      if (initialMeStatus === 401 && meCalls === 1) {
        return errorResponse(401, 'Authentication required')
      }
      return Response.json(envelope(miaManager))
    }
    if (url.pathname === '/api/v1/auth/csrf') {
      return Response.json(envelope({
        headerName: 'X-CSRF-TOKEN',
        parameterName: '_csrf',
        token: 'csrf-token',
      }))
    }
    if (url.pathname === '/api/v1/auth/login' && method === 'POST') {
      return Response.json(envelope(miaManager))
    }
    if (url.pathname === '/api/v1/auth/logout' && method === 'POST') {
      return Response.json(envelope(null))
    }
    if (url.pathname === '/api/v1/reference-data') {
      return Response.json(envelope(referenceData))
    }
    if (url.pathname === '/api/v1/leads/dashboard-summary') {
      return Response.json(envelope(summary))
    }
    if (url.pathname === '/api/v1/leads') {
      return Response.json(envelope(leadsPage))
    }
    if (url.pathname === '/api/v1/leads/70000000-0000-0000-0000-000000000001') {
      return Response.json(envelope(leadDetail))
    }
    return errorResponse(404, 'Not found')
  })
}

function errorResponse(status: number, message: string) {
  return Response.json(
    {
      timestamp: new Date().toISOString(),
      status,
      error: status === 401 ? 'Unauthorized' : 'Error',
      message,
      path: '/api',
      requestId: 'test-request',
    },
    { status },
  )
}
