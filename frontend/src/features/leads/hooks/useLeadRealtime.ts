import { useEffect, useRef } from 'react'
import { useQueryClient, type QueryClient } from '@tanstack/react-query'
import type {
  LeadChangedEvent,
  LeadDetailResponse,
  LeadSummaryResponse,
  PagedResponse,
} from '@/features/leads/types'

const LEAD_CHANGED_EVENT = 'lead-changed'
const LEAD_EVENTS_PATH = '/api/v1/leads/events'

export function useLeadRealtime(selectedLeadId?: string) {
  const queryClient = useQueryClient()
  const selectedLeadIdRef = useRef(selectedLeadId)

  useEffect(() => {
    selectedLeadIdRef.current = selectedLeadId
  }, [selectedLeadId])

  useEffect(() => {
    if (typeof EventSource === 'undefined') {
      return undefined
    }

    const eventSource = new EventSource(LEAD_EVENTS_PATH, { withCredentials: true })
    eventSource.onopen = () => {
      void refreshLeadQueries(queryClient, selectedLeadIdRef.current)
    }

    const onLeadChanged = (message: MessageEvent<string>) => {
      const event = parseLeadChangedEvent(message.data)
      if (!event) {
        return
      }

      patchCachedLeadStatus(queryClient, event)
      void refreshLeadQueries(queryClient, event.leadId)
    }

    eventSource.addEventListener(LEAD_CHANGED_EVENT, onLeadChanged)

    return () => {
      eventSource.removeEventListener(LEAD_CHANGED_EVENT, onLeadChanged)
      eventSource.close()
    }
  }, [queryClient])
}

export function patchCachedLeadStatus(queryClient: QueryClient, event: LeadChangedEvent) {
  if (event.changeType !== 'STATUS_CHANGED' || !event.status) {
    return
  }

  queryClient.setQueriesData<PagedResponse<LeadSummaryResponse>>(
    { queryKey: ['leads'] },
    (current) => {
      if (!current) {
        return current
      }
      return {
        ...current,
        items: current.items.map((lead) =>
          lead.id === event.leadId ? { ...lead, status: event.status! } : lead,
        ),
      }
    },
  )

  queryClient.setQueryData<LeadDetailResponse>(
    ['lead-detail', event.leadId],
    (current) => current ? { ...current, status: event.status! } : current,
  )
}

function refreshLeadQueries(queryClient: QueryClient, leadId?: string) {
  const invalidations = [
    queryClient.invalidateQueries({ queryKey: ['leads'] }),
    queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] }),
  ]

  if (leadId) {
    invalidations.push(queryClient.invalidateQueries({ queryKey: ['lead-detail', leadId] }))
  }

  return Promise.all(invalidations)
}

function parseLeadChangedEvent(data: string) {
  try {
    return JSON.parse(data) as LeadChangedEvent
  } catch {
    return undefined
  }
}
