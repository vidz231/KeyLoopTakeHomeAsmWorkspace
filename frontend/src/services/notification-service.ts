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
  const handleNotification = (event: MessageEvent<string>) => {
    try {
      onStatusChanged(JSON.parse(event.data) as LeadNotificationResponse)
    } catch {
      // Ignore malformed stream events and keep the subscription alive.
    }
  }

  events.addEventListener('lead-status-changed', handleNotification)
  events.addEventListener('lead-closure-requested', handleNotification)
  events.addEventListener('lead-closure-decided', handleNotification)

  return () => {
    events.removeEventListener('lead-status-changed', handleNotification)
    events.removeEventListener('lead-closure-requested', handleNotification)
    events.removeEventListener('lead-closure-decided', handleNotification)
    events.close()
  }
}
