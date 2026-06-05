import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { act, render, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { LeadChangedEvent } from '@/features/leads/types'
import { leadDetail, leadsPage } from '@/test/fixtures'
import { useLeadRealtime } from './useLeadRealtime'

class MockEventSource {
  static instances: MockEventSource[] = []

  readonly url: string
  readonly withCredentials: boolean
  onopen: ((event: Event) => void) | null = null
  private listeners = new Map<string, Set<(event: MessageEvent<string>) => void>>()

  constructor(url: string, options?: EventSourceInit) {
    this.url = url
    this.withCredentials = Boolean(options?.withCredentials)
    MockEventSource.instances.push(this)
  }

  addEventListener(type: string, listener: EventListener) {
    const listeners = this.listeners.get(type) ?? new Set()
    listeners.add(listener as (event: MessageEvent<string>) => void)
    this.listeners.set(type, listeners)
  }

  removeEventListener(type: string, listener: EventListener) {
    this.listeners.get(type)?.delete(listener as (event: MessageEvent<string>) => void)
  }

  close() {
    this.listeners.clear()
  }

  open() {
    this.onopen?.(new Event('open'))
  }

  emit(type: string, event: LeadChangedEvent) {
    const message = new MessageEvent<string>(type, { data: JSON.stringify(event) })
    this.listeners.get(type)?.forEach((listener) => listener(message))
  }
}

describe('useLeadRealtime', () => {
  afterEach(() => {
    MockEventSource.instances = []
    vi.unstubAllGlobals()
  })

  it('shouldOpenEventSourceWhenDashboardMounts', () => {
    vi.stubGlobal('EventSource', MockEventSource as unknown as typeof EventSource)

    renderWithQueryClient(new QueryClient())

    expect(MockEventSource.instances).toHaveLength(1)
    expect(MockEventSource.instances[0]).toMatchObject({
      url: '/api/v1/leads/events',
      withCredentials: true,
    })
  })

  it('shouldRefreshQueriesWhenLeadRealtimeEventArrives', async () => {
    vi.stubGlobal('EventSource', MockEventSource as unknown as typeof EventSource)
    const queryClient = new QueryClient()
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries')
    renderWithQueryClient(queryClient)
    invalidateSpy.mockClear()

    act(() => {
      MockEventSource.instances[0].emit('lead-changed', statusEvent())
    })

    await waitFor(() => {
      expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['leads'] })
      expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['dashboard-summary'] })
      expect(invalidateSpy).toHaveBeenCalledWith({
        queryKey: ['lead-detail', '70000000-0000-0000-0000-000000000001'],
      })
    })
  })

  it('shouldPatchCachedStatusWhenStatusEventArrives', () => {
    vi.stubGlobal('EventSource', MockEventSource as unknown as typeof EventSource)
    const queryClient = new QueryClient()
    queryClient.setQueryData(['leads', { page: 0, limit: 10 }], leadsPage)
    queryClient.setQueryData(['lead-detail', leadDetail.id], leadDetail)
    renderWithQueryClient(queryClient)

    act(() => {
      MockEventSource.instances[0].emit('lead-changed', statusEvent())
    })

    const cachedPage = queryClient.getQueryData<typeof leadsPage>(['leads', { page: 0, limit: 10 }])
    const cachedDetail = queryClient.getQueryData<typeof leadDetail>(['lead-detail', leadDetail.id])
    expect(cachedPage?.items[0].status).toBe('CONTACTED')
    expect(cachedDetail?.status).toBe('CONTACTED')
  })

  it('shouldRefreshQueriesWhenRealtimeConnectionOpens', async () => {
    vi.stubGlobal('EventSource', MockEventSource as unknown as typeof EventSource)
    const queryClient = new QueryClient()
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries')
    renderWithQueryClient(queryClient)

    act(() => {
      MockEventSource.instances[0].open()
    })

    await waitFor(() => {
      expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['leads'] })
      expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['dashboard-summary'] })
      expect(invalidateSpy).toHaveBeenCalledWith({
        queryKey: ['lead-detail', '70000000-0000-0000-0000-000000000001'],
      })
    })
  })
})

function renderWithQueryClient(queryClient: QueryClient) {
  return render(
    <QueryClientProvider client={queryClient}>
      <RealtimeHarness />
    </QueryClientProvider>,
  )
}

function RealtimeHarness() {
  useLeadRealtime('70000000-0000-0000-0000-000000000001')
  return null
}

function statusEvent(): LeadChangedEvent {
  return {
    eventId: '95000000-0000-0000-0000-000000000001',
    leadId: '70000000-0000-0000-0000-000000000001',
    changeType: 'STATUS_CHANGED',
    changedAt: '2026-05-29T09:00:00Z',
    status: 'CONTACTED',
  }
}
