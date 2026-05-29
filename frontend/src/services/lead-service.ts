import { apiRequest } from '@/lib/api-client'
import type {
  CreateLeadActivityRequest,
  CreateLeadRequest,
  DashboardSummaryResponse,
  LeadAssignmentResponse,
  LeadDetailResponse,
  LeadFilters,
  LeadStatus,
  LeadSummaryResponse,
  PagedResponse,
} from '@/features/leads/types'

export function fetchDashboardSummary(tokenUserId: string) {
  return apiRequest<DashboardSummaryResponse>('/api/v1/leads/dashboard-summary', {
    tokenUserId,
  })
}

export function fetchLeads(tokenUserId: string, filters: LeadFilters) {
  return apiRequest<PagedResponse<LeadSummaryResponse>>('/api/v1/leads', {
    tokenUserId,
    searchParams: filters,
  })
}

export function fetchLeadDetail(tokenUserId: string, leadId: string) {
  return apiRequest<LeadDetailResponse>(`/api/v1/leads/${leadId}`, {
    tokenUserId,
  })
}

export function updateLeadStatus(tokenUserId: string, leadId: string, status: LeadStatus) {
  return apiRequest<LeadDetailResponse>(`/api/v1/leads/${leadId}/status`, {
    method: 'PATCH',
    tokenUserId,
    body: { status },
  })
}

export function assignLead(tokenUserId: string, leadId: string, assignedToUserId: string) {
  return apiRequest<LeadAssignmentResponse>(`/api/v1/leads/${leadId}/assignment`, {
    method: 'PATCH',
    tokenUserId,
    body: { assignedToUserId },
  })
}

export function logLeadActivity(
  tokenUserId: string,
  leadId: string,
  request: CreateLeadActivityRequest,
) {
  return apiRequest(`/api/v1/leads/${leadId}/activities`, {
    method: 'POST',
    tokenUserId,
    body: request,
  })
}

export function createLead(tokenUserId: string, request: CreateLeadRequest) {
  return apiRequest<LeadDetailResponse>('/api/v1/leads', {
    method: 'POST',
    tokenUserId,
    body: request,
  })
}
