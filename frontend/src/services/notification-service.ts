import { apiRequest } from '@/lib/api-client'
import type {
  LeadNotificationResponse,
  MarkAllNotificationsReadResponse,
  NotificationListResponse,
} from '@/features/leads/types'

type StatusChangedHandler = (notification: LeadNotificationResponse) => void

export function fetchNotifications() {
  return apiRequest<NotificationListResponse>('/api/v1/notifications', {
    searchParams: {
      unreadOnly: 'false',
      page: 0,
      limit: 20,
    },
  })
}

export function markNotificationRead(notificationId: string) {
  return apiRequest<LeadNotificationResponse>(`/api/v1/notifications/${notificationId}/read`, {
    method: 'PATCH',
  })
}

export function markAllNotificationsRead() {
  return apiRequest<MarkAllNotificationsReadResponse>('/api/v1/notifications/read-all', {
    method: 'PATCH',
  })
}

export function subscribeToLeadStatusNotifications(onStatusChanged: StatusChangedHandler) {
  if (typeof EventSource === 'undefined') {
    return () => undefined
  }

  const events = new EventSource('/api/v1/notifications/stream', {
    withCredentials: true,
  })
  const handleStatusChanged = (event: MessageEvent<string>) => {
    try {
      onStatusChanged(JSON.parse(event.data) as LeadNotificationResponse)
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
