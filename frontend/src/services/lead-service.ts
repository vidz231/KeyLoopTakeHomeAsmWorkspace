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

export function fetchDashboardSummary() {
  return apiRequest<DashboardSummaryResponse>('/api/v1/leads/dashboard-summary')
}

export function fetchLeads(filters: LeadFilters) {
  return apiRequest<PagedResponse<LeadSummaryResponse>>('/api/v1/leads', {
    searchParams: leadSearchParams(filters),
  })
}

function leadSearchParams(filters: LeadFilters) {
  return {
    q: filters.q,
    page: filters.page,
    limit: filters.limit,
    status: filters.status,
    sourceCode: filters.sourceCode,
    campaignId: filters.campaignId,
    assignedUserId: filters.assignedUserId,
  }
}

export function fetchLeadDetail(leadId: string) {
  return apiRequest<LeadDetailResponse>(`/api/v1/leads/${leadId}`)
}

export function updateLeadStatus(leadId: string, status: LeadStatus) {
  return apiRequest<LeadDetailResponse>(`/api/v1/leads/${leadId}/status`, {
    method: 'PATCH',
    body: { status },
  })
}

export function assignLead(leadId: string, assignedToUserId: string) {
  return apiRequest<LeadAssignmentResponse>(`/api/v1/leads/${leadId}/assignment`, {
    method: 'PATCH',
    body: { assignedToUserId },
  })
}

export function logLeadActivity(
  leadId: string,
  request: CreateLeadActivityRequest,
) {
  return apiRequest(`/api/v1/leads/${leadId}/activities`, {
    method: 'POST',
    body: request,
  })
}

export function createLead(request: CreateLeadRequest) {
  return apiRequest<LeadDetailResponse>('/api/v1/leads', {
    method: 'POST',
    body: request,
  })
}
