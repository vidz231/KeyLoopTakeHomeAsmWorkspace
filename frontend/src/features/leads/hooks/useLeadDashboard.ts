import { useEffect } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import {
  assignLead,
  createLead,
  createLeadClosureRequest,
  fetchDashboardSummary,
  fetchLeadDetail,
  fetchLeads,
  logLeadActivity,
  reviewLeadClosureRequest,
  updateLeadStatus,
} from '@/services/lead-service'
import {
  fetchCurrentUser,
  fetchReferenceData,
} from '@/services/reference-data-service'
import { subscribeToLeadStatusNotifications } from '@/services/notification-service'
import type {
  CreateLeadActivityRequest,
  CreateLeadClosureRequestRequest,
  CreateLeadRequest,
  LeadFilters,
  LeadNotificationResponse,
  LeadStatus,
  NotificationListResponse,
  ReviewLeadClosureRequestRequest,
  UpdateLeadStatusRequest,
} from '@/features/leads/types'

export function useLeadDashboard(
  filters: LeadFilters,
) {
  const currentUser = useQuery({
    queryKey: ['current-user'],
    queryFn: () => fetchCurrentUser(),
  })
  const referenceData = useQuery({
    queryKey: ['reference-data'],
    queryFn: () => fetchReferenceData(),
  })
  const summary = useQuery({
    queryKey: ['dashboard-summary'],
    queryFn: () => fetchDashboardSummary(),
  })
  const leads = useQuery({
    queryKey: ['leads', filters],
    queryFn: () => fetchLeads(filters),
  })

  return { currentUser, referenceData, summary, leads }
}

export function useLeadDetail(selectedLeadId?: string) {
  const detail = useQuery({
    queryKey: ['lead-detail', selectedLeadId],
    queryFn: () => fetchLeadDetail(selectedLeadId ?? ''),
    enabled: Boolean(selectedLeadId),
  })

  return detail
}

export function useLeadNotifications(currentUserId?: string) {
  const queryClient = useQueryClient()

  useEffect(() => {
    if (!currentUserId) {
      return undefined
    }

    return subscribeToLeadStatusNotifications((notification) => {
      toast.info(notificationTitle(notification), {
        description: notification.payload.vehicleDisplayName,
      })
      queryClient.setQueryData<NotificationListResponse | undefined>(
        ['notifications'],
        (current) => prependNotification(current, notification),
      )
      void Promise.all([
        queryClient.invalidateQueries({ queryKey: ['notifications'] }),
        queryClient.invalidateQueries({ queryKey: ['leads'] }),
        queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] }),
        queryClient.invalidateQueries({ queryKey: ['lead-detail'] }),
      ])
    })
  }, [currentUserId, queryClient])
}

export function useLeadMutations() {
  const queryClient = useQueryClient()
  const invalidateLeads = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['leads'] }),
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] }),
      queryClient.invalidateQueries({ queryKey: ['lead-detail'] }),
    ])
  }

  const updateStatus = useMutation({
    mutationFn: ({ leadId, request }: { leadId: string; request: UpdateLeadStatusRequest }) =>
      updateLeadStatus(leadId, request),
    onSuccess: async () => {
      await invalidateLeads()
      toast.success('Lead status updated')
    },
  })

  const assign = useMutation({
    mutationFn: ({ leadId, assignedToUserId }: { leadId: string; assignedToUserId: string }) =>
      assignLead(leadId, assignedToUserId),
    onSuccess: async () => {
      await invalidateLeads()
      toast.success('Lead assignment updated')
    },
  })

  const activity = useMutation({
    mutationFn: ({ leadId, request }: { leadId: string; request: CreateLeadActivityRequest }) =>
      logLeadActivity(leadId, request),
    onSuccess: async () => {
      await invalidateLeads()
      toast.success('Activity logged')
    },
  })

  const requestClosure = useMutation({
    mutationFn: ({ leadId, request }: { leadId: string; request: CreateLeadClosureRequestRequest }) =>
      createLeadClosureRequest(leadId, request),
    onSuccess: async () => {
      await invalidateLeads()
      toast.success('Closure request submitted')
    },
  })

  const reviewClosure = useMutation({
    mutationFn: ({
      leadId,
      requestId,
      request,
    }: {
      leadId: string
      requestId: string
      request: ReviewLeadClosureRequestRequest
    }) => reviewLeadClosureRequest(leadId, requestId, request),
    onSuccess: async () => {
      await invalidateLeads()
      toast.success('Closure request reviewed')
    },
  })

  const create = useMutation({
    mutationFn: (request: CreateLeadRequest) => createLead(request),
    onSuccess: async () => {
      await invalidateLeads()
      toast.success('Lead created')
    },
  })

  return { updateStatus, assign, activity, requestClosure, reviewClosure, create }
}

function labelizeNotificationStatus(status: LeadStatus) {
  return status
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ')
}

function notificationTitle(notification: LeadNotificationResponse) {
  if (notification.type === 'LEAD_CLOSURE_REQUESTED') {
    return `${notification.payload.requesterDisplayName} requested ${labelizeNotificationStatus(notification.payload.requestedStatus)} for ${notification.payload.customerDisplayName}`
  }
  if (notification.type === 'LEAD_CLOSURE_DECIDED') {
    return `${notification.payload.reviewerDisplayName} ${notification.payload.decision.toLowerCase()} closure for ${notification.payload.customerDisplayName}`
  }
  return `${notification.payload.actorDisplayName} changed ${notification.payload.customerDisplayName} to ${labelizeNotificationStatus(notification.payload.newStatus)}`
}

function prependNotification(
  current: NotificationListResponse | undefined,
  notification: LeadNotificationResponse,
) {
  if (!current) {
    return current
  }
  const previous = current.items.find((item) => item.notificationId === notification.notificationId)
  const previousUnread = previous ? !previous.readAt : false
  const unreadDelta = Number(!notification.readAt) - Number(previousUnread)
  return {
    ...current,
    items: [
      notification,
      ...current.items.filter((item) => item.notificationId !== notification.notificationId),
    ].slice(0, current.limit),
    totalItems: previous ? current.totalItems : current.totalItems + 1,
    unreadCount: Math.max(0, current.unreadCount + unreadDelta),
  }
}
