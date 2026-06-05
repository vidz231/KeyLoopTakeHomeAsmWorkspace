import { useEffect } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import {
  assignLead,
  createLead,
  fetchDashboardSummary,
  fetchLeadDetail,
  fetchLeads,
  logLeadActivity,
  updateLeadStatus,
} from '@/services/lead-service'
import {
  fetchCurrentUser,
  fetchReferenceData,
} from '@/services/reference-data-service'
import { subscribeToLeadStatusNotifications } from '@/services/notification-service'
import type {
  CreateLeadActivityRequest,
  CreateLeadRequest,
  LeadFilters,
  LeadStatus,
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
      toast.info(
        `${notification.actorDisplayName} changed ${notification.customerDisplayName} to ${labelizeNotificationStatus(notification.newStatus)}`,
        {
          description: notification.vehicleDisplayName,
        },
      )
      void Promise.all([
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
    mutationFn: ({ leadId, status }: { leadId: string; status: LeadStatus }) =>
      updateLeadStatus(leadId, status),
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

  const create = useMutation({
    mutationFn: (request: CreateLeadRequest) => createLead(request),
    onSuccess: async () => {
      await invalidateLeads()
      toast.success('Lead created')
    },
  })

  return { updateStatus, assign, activity, create }
}

function labelizeNotificationStatus(status: LeadStatus) {
  return status
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ')
}
