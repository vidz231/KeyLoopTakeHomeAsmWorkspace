import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { BellIcon, CheckIcon, CheckCheckIcon } from 'lucide-react'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import type { LeadNotificationResponse, NotificationListResponse } from '@/features/leads/types'
import { labelize, shortDateTime } from '@/lib/format'
import {
  fetchNotifications,
  markAllNotificationsRead,
  markNotificationRead,
} from '@/services/notification-service'

export function NotificationDropdown() {
  const queryClient = useQueryClient()
  const notifications = useQuery({
    queryKey: ['notifications'],
    queryFn: () => fetchNotifications(),
  })
  const markRead = useMutation({
    mutationFn: (notificationId: string) => markNotificationRead(notificationId),
    onSuccess: (notification) => {
      updateNotificationCache(queryClient, notification)
      void queryClient.invalidateQueries({ queryKey: ['notifications'] })
    },
  })
  const markAllRead = useMutation({
    mutationFn: () => markAllNotificationsRead(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['notifications'] })
    },
  })

  const data = notifications.data
  const unreadCount = data?.unreadCount ?? 0
  const isBusy = markRead.isPending || markAllRead.isPending

  return (
    <DropdownMenu>
      <DropdownMenuTrigger
        render={
          <Button
            className="relative"
            size="icon"
            variant="outline"
            aria-label={unreadCount > 0 ? `Notifications, ${unreadCount} unread` : 'Notifications'}
          />
        }
      >
        <BellIcon />
        {unreadCount > 0 && (
          <span className="absolute -right-1 -top-1 grid min-w-4 place-items-center rounded-full bg-red-600 px-1 text-[10px] font-semibold leading-4 text-white">
            {unreadCount > 9 ? '9+' : unreadCount}
          </span>
        )}
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="w-80 p-0">
        <div className="flex items-center justify-between border-b px-3 py-2">
          <div className="flex flex-col">
            <span className="text-sm font-semibold">Notifications</span>
            <span className="text-xs text-muted-foreground">{unreadCount} unread</span>
          </div>
          <Button
            size="sm"
            variant="ghost"
            disabled={unreadCount === 0 || isBusy}
            onClick={() => markAllRead.mutate()}
          >
            <CheckCheckIcon data-icon="inline-start" />
            Mark all
          </Button>
        </div>
        <div className="max-h-96 overflow-y-auto">
          {notifications.isLoading ? (
            <div className="px-3 py-6 text-sm text-muted-foreground">Loading notifications...</div>
          ) : data?.items.length ? (
            data.items.map((notification) => (
              <NotificationRow
                key={notification.notificationId}
                notification={notification}
                isBusy={isBusy}
                onMarkRead={(notificationId) => markRead.mutate(notificationId)}
              />
            ))
          ) : (
            <div className="px-3 py-6 text-sm text-muted-foreground">No notifications yet.</div>
          )}
        </div>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}

function NotificationRow({
  notification,
  isBusy,
  onMarkRead,
}: {
  notification: LeadNotificationResponse
  isBusy: boolean
  onMarkRead: (notificationId: string) => void
}) {
  const isUnread = !notification.readAt
  return (
    <div className={`border-b px-3 py-3 text-sm last:border-b-0 ${isUnread ? 'bg-blue-50/60' : ''}`}>
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <div className="flex items-center gap-2">
            <span className="truncate font-medium">{notification.payload.customerDisplayName}</span>
            {isUnread && <span className="rounded-full bg-blue-600 px-1.5 py-0.5 text-[10px] font-semibold text-white">Unread</span>}
          </div>
          <p className="mt-1 leading-snug text-muted-foreground">
            {notificationMessage(notification)}
          </p>
          <p className="mt-1 text-xs text-muted-foreground">
            {notification.payload.vehicleDisplayName} · {shortDateTime(notification.createdAt)}
          </p>
        </div>
        {isUnread && (
          <Button
            className="shrink-0"
            size="icon-xs"
            variant="ghost"
            aria-label={`Mark ${notification.payload.customerDisplayName} notification read`}
            disabled={isBusy}
            onClick={() => onMarkRead(notification.notificationId)}
          >
            <CheckIcon />
          </Button>
        )}
      </div>
    </div>
  )
}

function notificationMessage(notification: LeadNotificationResponse) {
  if (notification.type === 'LEAD_CLOSURE_REQUESTED') {
    return `${notification.payload.requesterDisplayName} requested ${labelize(notification.payload.requestedStatus)}.`
  }
  if (notification.type === 'LEAD_CLOSURE_DECIDED') {
    return `${notification.payload.reviewerDisplayName} ${notification.payload.decision.toLowerCase()} ${labelize(notification.payload.requestedStatus)}.`
  }
  return `${notification.payload.actorDisplayName} changed status from ${labelize(notification.payload.previousStatus)} to ${labelize(notification.payload.newStatus)}.`
}

function updateNotificationCache(
  queryClient: ReturnType<typeof useQueryClient>,
  notification: LeadNotificationResponse,
) {
  queryClient.setQueryData<NotificationListResponse | undefined>(['notifications'], (current) => {
    if (!current) {
      return current
    }
    const previous = current.items.find((item) => item.notificationId === notification.notificationId)
    const unreadCount = previous && !previous.readAt
      ? Math.max(0, current.unreadCount - 1)
      : current.unreadCount
    return {
      ...current,
      unreadCount,
      items: current.items.map((item) =>
        item.notificationId === notification.notificationId ? notification : item,
      ),
    }
  })
}
