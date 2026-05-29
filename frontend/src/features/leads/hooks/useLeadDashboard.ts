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
import type {
  CreateLeadActivityRequest,
  CreateLeadRequest,
  LeadFilters,
  LeadStatus,
} from '@/features/leads/types'

export function useLeadDashboard(
  tokenUserId: string,
  filters: LeadFilters,
) {
  const currentUser = useQuery({
    queryKey: ['current-user', tokenUserId],
    queryFn: () => fetchCurrentUser(tokenUserId),
  })
  const referenceData = useQuery({
    queryKey: ['reference-data', tokenUserId],
    queryFn: () => fetchReferenceData(tokenUserId),
  })
  const summary = useQuery({
    queryKey: ['dashboard-summary', tokenUserId],
    queryFn: () => fetchDashboardSummary(tokenUserId),
  })
  const leads = useQuery({
    queryKey: ['leads', tokenUserId, filters],
    queryFn: () => fetchLeads(tokenUserId, filters),
  })

  return { currentUser, referenceData, summary, leads }
}

export function useLeadDetail(tokenUserId: string, selectedLeadId?: string) {
  const detail = useQuery({
    queryKey: ['lead-detail', tokenUserId, selectedLeadId],
    queryFn: () => fetchLeadDetail(tokenUserId, selectedLeadId ?? ''),
    enabled: Boolean(selectedLeadId),
  })

  return detail
}

export function useLeadMutations(tokenUserId: string) {
  const queryClient = useQueryClient()
  const invalidateLeads = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['leads', tokenUserId] }),
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary', tokenUserId] }),
      queryClient.invalidateQueries({ queryKey: ['lead-detail', tokenUserId] }),
    ])
  }

  const updateStatus = useMutation({
    mutationFn: ({ leadId, status }: { leadId: string; status: LeadStatus }) =>
      updateLeadStatus(tokenUserId, leadId, status),
    onSuccess: async () => {
      await invalidateLeads()
      toast.success('Lead status updated')
    },
  })

  const assign = useMutation({
    mutationFn: ({ leadId, assignedToUserId }: { leadId: string; assignedToUserId: string }) =>
      assignLead(tokenUserId, leadId, assignedToUserId),
    onSuccess: async () => {
      await invalidateLeads()
      toast.success('Lead assignment updated')
    },
  })

  const activity = useMutation({
    mutationFn: ({ leadId, request }: { leadId: string; request: CreateLeadActivityRequest }) =>
      logLeadActivity(tokenUserId, leadId, request),
    onSuccess: async () => {
      await invalidateLeads()
      toast.success('Activity logged')
    },
  })

  const create = useMutation({
    mutationFn: (request: CreateLeadRequest) => createLead(tokenUserId, request),
    onSuccess: async () => {
      await invalidateLeads()
      toast.success('Lead created')
    },
  })

  return { updateStatus, assign, activity, create }
}
