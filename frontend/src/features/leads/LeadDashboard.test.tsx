import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import { useState } from 'react'
import { afterAll, afterEach, beforeAll, describe, expect, it, vi } from 'vitest'
import { TooltipProvider } from '@/components/ui/tooltip'
import { LeadDashboard } from './LeadDashboard'
import {
  envelope,
  leadDetail,
  leadsPage,
  miaManager,
  notificationsPage,
  referenceData,
  statusNotification,
  summary,
} from '@/test/fixtures'
import type { CreateLeadActivityRequest, LeadFilters, NotificationListResponse } from '@/features/leads/types'

const requestedPaths: string[] = []
const requestedLeadSearches: string[] = []
const initialFilters: LeadFilters = {
  page: 0,
  limit: 10,
}

class MockEventSource {
  static instances: MockEventSource[] = []

  readonly url: string
  readonly withCredentials: boolean
  readonly close = vi.fn()
  private readonly listeners = new Map<string, EventListener[]>()

  constructor(url: string, options?: EventSourceInit) {
    this.url = url
    this.withCredentials = Boolean(options?.withCredentials)
    MockEventSource.instances.push(this)
  }

  addEventListener(type: string, listener: EventListener) {
    this.listeners.set(type, [...(this.listeners.get(type) ?? []), listener])
  }

  removeEventListener(type: string, listener: EventListener) {
    this.listeners.set(
      type,
      (this.listeners.get(type) ?? []).filter((candidate) => candidate !== listener),
    )
  }

  emit(type: string, data: unknown) {
    for (const listener of this.listeners.get(type) ?? []) {
      listener(new MessageEvent(type, { data: JSON.stringify(data) }))
    }
  }
}

vi.mock('sonner', () => ({
  toast: {
    info: vi.fn(),
    success: vi.fn(),
  },
}))

const server = setupServer(
  http.get('*/api/v1/auth/csrf', () => HttpResponse.json(envelope({
    headerName: 'X-CSRF-TOKEN',
    token: 'csrf-token',
  }))),
  http.get('*/api/v1/me', ({ request }) => {
    requestedPaths.push(new URL(request.url).pathname)
    return HttpResponse.json(envelope(miaManager))
  }),
  http.get('*/api/v1/reference-data', ({ request }) => {
    requestedPaths.push(new URL(request.url).pathname)
    return HttpResponse.json(envelope(referenceData))
  }),
  http.get('*/api/v1/auth/csrf', ({ request }) => {
    requestedPaths.push(new URL(request.url).pathname)
    return HttpResponse.json(envelope({ headerName: 'X-CSRF-TOKEN', token: 'test-csrf-token' }))
  }),
  http.get('*/api/v1/leads/dashboard-summary', ({ request }) => {
    requestedPaths.push(new URL(request.url).pathname)
    return HttpResponse.json(envelope(summary))
  }),
  http.get('*/api/v1/leads', ({ request }) => {
    const url = new URL(request.url)
    requestedPaths.push(url.pathname)
    requestedLeadSearches.push(url.searchParams.toString())
    return HttpResponse.json(envelope(leadsPage))
  }),
  http.get('*/api/v1/leads/:leadId', ({ request }) => {
    requestedPaths.push(new URL(request.url).pathname)
    return HttpResponse.json(envelope(leadDetail))
  }),
)

describe('LeadDashboard', () => {
  beforeAll(() => server.listen())
  afterEach(() => {
    requestedPaths.length = 0
    requestedLeadSearches.length = 0
    MockEventSource.instances.length = 0
    server.resetHandlers()
    vi.unstubAllGlobals()
  })
  afterAll(() => server.close())

  it('shouldRenderInboxWithoutLeadDetailSheetWhenDashboardLoads', async () => {
    renderDashboard()

    expect((await screen.findAllByText('Sam Taylor')).length).toBeGreaterThan(0)
    expect(screen.getByText('Lead Inbox')).toBeInTheDocument()
    expect(screen.getAllByText('2025 BMW i4')[0]).toBeInTheDocument()
    expect(screen.queryByRole('dialog', { name: 'Lead detail' })).not.toBeInTheDocument()
    expect(screen.queryByText('Activity Timeline')).not.toBeInTheDocument()
    await waitFor(() => {
      expect(requestedPaths).toEqual(
        expect.arrayContaining([
          '/api/v1/me',
          '/api/v1/reference-data',
          '/api/v1/leads/dashboard-summary',
          '/api/v1/leads',
        ]),
      )
    })
    expect(requestedPaths).not.toContain('/api/v1/leads/70000000-0000-0000-0000-000000000001')
  })

  it('shouldOpenLeadDetailSheetWhenViewDetailsIsClicked', async () => {
    renderDashboard()

    await userEvent.click((await screen.findAllByRole('button', { name: 'View details for Sam Taylor' }))[0])

    expect(await screen.findByRole('dialog', { name: 'Lead detail' })).toBeInTheDocument()
    expect(await screen.findByText('Activity Timeline')).toBeInTheDocument()
    await waitFor(() => {
      expect(requestedPaths).toContain('/api/v1/leads/70000000-0000-0000-0000-000000000001')
    })
  })

  it('shouldApplyFollowUpDueFilterWhenSummaryCardClicked', async () => {
    renderDashboard()

    expect((await screen.findAllByText('Sam Taylor')).length).toBeGreaterThan(0)
    requestedLeadSearches.length = 0
    await userEvent.click(screen.getByRole('button', { name: 'Show due follow-ups' }))

    await waitFor(() => {
      expect(
        requestedLeadSearches.some((search) =>
          new URLSearchParams(search).get('followUpDue') === 'true',
        ),
      ).toBe(true)
    })
  })

  it('shouldFilterDashboardWhenPendingClosureSummaryClicked', async () => {
    renderDashboard()

    expect((await screen.findAllByText('Sam Taylor')).length).toBeGreaterThan(0)
    requestedLeadSearches.length = 0
    await userEvent.click(screen.getByRole('button', { name: 'Show pending closure requests' }))

    await waitFor(() => {
      expect(
        requestedLeadSearches.some((search) =>
          new URLSearchParams(search).get('closurePending') === 'true',
        ),
      ).toBe(true)
    })
  })

  it('givenDueFollowUpWhenSummaryCardClickedThenDueLeadQueueIsShown', async () => {
    server.use(
      http.get('*/api/v1/leads', ({ request }) => {
        const url = new URL(request.url)
        requestedPaths.push(url.pathname)
        requestedLeadSearches.push(url.searchParams.toString())
        const dueOnly = url.searchParams.get('followUpDue') === 'true'
        return HttpResponse.json(envelope(dueOnly ? leadsPage : { ...leadsPage, items: [], totalItems: 0 }))
      }),
    )

    renderDashboard()

    expect(await screen.findByRole('heading', { name: 'No leads found' })).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Show due follow-ups' }))

    expect((await screen.findAllByText('Sam Taylor')).length).toBeGreaterThan(0)
    await waitFor(() => {
      expect(
        requestedLeadSearches.some((search) =>
          new URLSearchParams(search).get('followUpDue') === 'true',
        ),
      ).toBe(true)
    })
  })

  it('givenOpenFollowUpWhenCompletedWithActivityThenTaskLeavesDueQueue', async () => {
    let completed = false
    let postedActivity: CreateLeadActivityRequest | undefined
    server.use(
      http.get('*/api/v1/leads', ({ request }) => {
        const url = new URL(request.url)
        requestedPaths.push(url.pathname)
        requestedLeadSearches.push(url.searchParams.toString())
        if (url.searchParams.get('followUpDue') === 'true' && completed) {
          return HttpResponse.json(envelope({ ...leadsPage, items: [], totalItems: 0 }))
        }
        return HttpResponse.json(envelope(leadsPage))
      }),
      http.post('*/api/v1/leads/:leadId/activities', async ({ request }) => {
        postedActivity = await request.json() as CreateLeadActivityRequest
        completed = Boolean(postedActivity.completedFollowUpId)
        return HttpResponse.json(envelope({
          ...leadDetail.activities[0],
          id: '90000000-0000-0000-0000-000000000099',
          summary: postedActivity.summary,
          notes: postedActivity.notes ?? null,
          nextFollowUpAt: postedActivity.nextFollowUpAt ?? null,
        }))
      }),
    )

    renderDashboard({ initialFilters: { ...initialFilters, followUpDue: true } })

    await userEvent.click((await screen.findAllByRole('button', { name: 'View details for Sam Taylor' }))[0])
    await userEvent.click(await screen.findByRole('button', { name: 'Log Activity' }))
    const activityDialog = await screen.findByRole('dialog', { name: 'Log activity' })
    await userEvent.click(within(activityDialog).getByLabelText('Complete follow-up'))
    await userEvent.click(await screen.findByRole('option', { name: /30 May/ }))
    await userEvent.type(within(activityDialog).getByLabelText('Summary'), 'Completed due follow-up call')
    await userEvent.click(within(activityDialog).getByRole('button', { name: 'Save Activity' }))

    await waitFor(() => {
      expect(postedActivity?.completedFollowUpId).toBe(leadDetail.followUps[0].id)
    })
    expect(await screen.findByRole('heading', { name: 'No leads found' })).toBeInTheDocument()
  })

  it('shouldShowLoadingStateWhenLeadDetailSheetIsFetching', async () => {
    let resolveDetail: (() => void) | undefined
    server.use(
      http.get('*/api/v1/leads/:leadId', async ({ request }) => {
        requestedPaths.push(new URL(request.url).pathname)
        await new Promise<void>((resolve) => {
          resolveDetail = resolve
        })
        return HttpResponse.json(envelope(leadDetail))
      }),
    )

    renderDashboard()

    await userEvent.click((await screen.findAllByRole('button', { name: 'View details for Sam Taylor' }))[0])

    expect(await screen.findByRole('status', { name: 'Loading lead detail' })).toBeInTheDocument()

    resolveDetail?.()
    expect(await screen.findByText('Activity Timeline')).toBeInTheDocument()
  })

  it('shouldPrependStreamedNotificationWhenStatusEventArrives', async () => {
    vi.stubGlobal('EventSource', MockEventSource)
    const queryClient = new QueryClient({
      defaultOptions: { queries: { retry: false } },
    })
    queryClient.setQueryData<NotificationListResponse>(['notifications'], {
      ...notificationsPage,
      items: [],
      totalItems: 0,
      unreadCount: 0,
    })

    render(
      <QueryClientProvider client={queryClient}>
        <TooltipProvider>
          <LeadDashboard
            currentUser={miaManager}
            filters={initialFilters}
            onFiltersChange={() => undefined}
            onSelectedLeadChange={() => undefined}
          />
        </TooltipProvider>
      </QueryClientProvider>,
    )

    expect((await screen.findAllByText('Sam Taylor')).length).toBeGreaterThan(0)
    const notificationStream = MockEventSource.instances.find(
      (instance) => instance.url === '/api/v1/notifications/stream',
    )
    expect(notificationStream).toMatchObject({
      url: '/api/v1/notifications/stream',
      withCredentials: true,
    })

    requestedPaths.length = 0
    notificationStream?.emit('lead-status-changed', statusNotification)

    await waitFor(() => {
      expect(queryClient.getQueryData<NotificationListResponse>(['notifications'])?.items[0])
        .toEqual(statusNotification)
      expect(requestedPaths).toEqual(
        expect.arrayContaining([
          '/api/v1/leads/dashboard-summary',
          '/api/v1/leads',
        ]),
      )
    })
  })

  it('shouldRefreshLeadDataWhenActivityIsLogged', async () => {
    server.use(
      http.post('*/api/v1/leads/:leadId/activities', ({ request }) => {
        requestedPaths.push(new URL(request.url).pathname)
        return HttpResponse.json(envelope({
          ...leadDetail.activities[0],
          id: '90000000-0000-0000-0000-000000000100',
          type: 'NOTE',
          summary: 'Logged dashboard follow-up',
          notes: null,
          occurredAt: '2026-05-29T09:00:00Z',
          nextFollowUpAt: null,
          createdAt: '2026-05-29T09:00:01Z',
        }))
      }),
    )

    renderDashboard()

    await userEvent.click((await screen.findAllByRole('button', { name: 'View details for Sam Taylor' }))[0])
    expect(await screen.findByText('Activity Timeline')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Log Activity' }))
    const activityDialog = await screen.findByRole('dialog', { name: 'Log activity' })

    requestedPaths.length = 0
    await userEvent.type(within(activityDialog).getByLabelText('Summary'), 'Logged dashboard follow-up')
    await userEvent.click(within(activityDialog).getByRole('button', { name: 'Save Activity' }))

    await waitFor(() => {
      expect(requestedPaths).toEqual(
        expect.arrayContaining([
          '/api/v1/leads/70000000-0000-0000-0000-000000000001/activities',
          '/api/v1/leads/dashboard-summary',
          '/api/v1/leads',
          '/api/v1/leads/70000000-0000-0000-0000-000000000001',
        ]),
      )
    })
  })
})

function renderDashboard(options: { initialFilters?: LeadFilters } = {}) {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })

  function LeadDashboardHarness() {
    const [selectedLeadId, setSelectedLeadId] = useState<string>()
    const [filters, setFilters] = useState<LeadFilters>(options.initialFilters ?? initialFilters)

    return (
      <LeadDashboard
        currentUser={miaManager}
        filters={filters}
        onFiltersChange={(action) =>
          setFilters((current) => (typeof action === 'function' ? action(current) : action))
        }
        selectedLeadId={selectedLeadId}
        onSelectedLeadChange={(leadId) => setSelectedLeadId(leadId)}
      />
    )
  }

  render(
    <QueryClientProvider client={queryClient}>
      <TooltipProvider>
        <LeadDashboardHarness />
      </TooltipProvider>
    </QueryClientProvider>,
  )
}
