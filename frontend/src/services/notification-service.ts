import type { LeadStatusChangedNotification } from '@/features/leads/types'

type StatusChangedHandler = (notification: LeadStatusChangedNotification) => void

export function subscribeToLeadStatusNotifications(onStatusChanged: StatusChangedHandler) {
  if (typeof EventSource === 'undefined') {
    return () => undefined
  }

  const events = new EventSource('/api/v1/notifications/stream', {
    withCredentials: true,
  })
  const handleStatusChanged = (event: MessageEvent<string>) => {
    try {
      onStatusChanged(JSON.parse(event.data) as LeadStatusChangedNotification)
    } catch {
      // Ignore malformed stream events and keep the subscription alive.
    }
  }

  events.addEventListener('lead-status-changed', handleStatusChanged)

  return () => {
    events.removeEventListener('lead-status-changed', handleStatusChanged)
    events.close()
  }
}
