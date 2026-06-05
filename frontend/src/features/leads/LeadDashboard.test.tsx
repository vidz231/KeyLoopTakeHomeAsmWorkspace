import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest'
import { TooltipProvider } from '@/components/ui/tooltip'
import { LeadDashboard } from './LeadDashboard'
import {
  envelope,
  leadDetail,
  leadsPage,
  miaManager,
  referenceData,
  summary,
} from '@/test/fixtures'
import type { LeadFilters } from './types'

const requestedPaths: string[] = []
const initialFilters: LeadFilters = {
  page: 0,
  limit: 10,
}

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
    server.resetHandlers()
  })
  afterAll(() => server.close())

  it('shouldRenderInboxWithoutLeadDetailSheetWhenDashboardLoads', async () => {
    renderDashboard()

    expect(await screen.findByText('Sam Taylor')).toBeInTheDocument()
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

    await userEvent.click(await screen.findByRole('button', { name: 'View details for Sam Taylor' }))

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

    await userEvent.click(await screen.findByRole('button', { name: 'View details for Sam Taylor' }))

    expect(await screen.findByRole('status', { name: 'Loading lead detail' })).toBeInTheDocument()

    resolveDetail?.()
    expect(await screen.findByText('Activity Timeline')).toBeInTheDocument()
  })
})

function renderDashboard() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })

  render(
    <QueryClientProvider client={queryClient}>
      <TooltipProvider>
        <LeadDashboard
          currentUser={miaManager}
          filters={initialFilters}
          onFiltersChange={() => undefined}
        />
      </TooltipProvider>
    </QueryClientProvider>,
  )
}
