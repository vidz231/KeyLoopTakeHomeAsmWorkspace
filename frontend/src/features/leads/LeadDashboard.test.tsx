import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor } from '@testing-library/react'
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
import type { LeadFilters, NotificationListResponse } from '@/features/leads/types'

const requestedPaths: string[] = []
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
  http.get('*/api/v1/me', ({ request }) => {
    requestedPaths.push(new URL(request.url).pathname)
    return HttpResponse.json(envelope(miaManager))
  }),
  http.get('*/api/v1/reference-data', ({ request }) => {
    requestedPaths.push(new URL(request.url).pathname)
    return HttpResponse.json(envelope(referenceData))
  }),
  http.get('*/api/v1/leads/dashboard-summary', ({ request }) => {
    requestedPaths.push(new URL(request.url).pathname)
    return HttpResponse.json(envelope(summary))
  }),
  http.get('*/api/v1/leads', ({ request }) => {
    requestedPaths.push(new URL(request.url).pathname)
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
})

function renderDashboard() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })

  function LeadDashboardHarness() {
    const [selectedLeadId, setSelectedLeadId] = useState<string>()

    return (
      <LeadDashboard
        currentUser={miaManager}
        filters={initialFilters}
        onFiltersChange={() => undefined}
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
