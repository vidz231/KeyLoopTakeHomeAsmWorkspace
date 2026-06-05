import { apiRequest } from '@/lib/api-client'
import type {
  CreateLeadActivityRequest,
  CreateLeadClosureRequestRequest,
  CreateLeadRequest,
  DashboardSummaryResponse,
  LeadAssignmentResponse,
  LeadClosureRequestResponse,
  LeadDetailResponse,
  LeadFilters,
  LeadSummaryResponse,
  PagedResponse,
  ReviewLeadClosureRequestRequest,
  UpdateLeadStatusRequest,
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
    followUpDue: filters.followUpDue ? 'true' : undefined,
    closurePending: filters.closurePending ? 'true' : undefined,
  }
}

export function fetchLeadDetail(leadId: string) {
  return apiRequest<LeadDetailResponse>(`/api/v1/leads/${leadId}`)
}

export function updateLeadStatus(leadId: string, request: UpdateLeadStatusRequest) {
  return apiRequest<LeadDetailResponse>(`/api/v1/leads/${leadId}/status`, {
    method: 'PATCH',
    body: {
      status: request.status,
      reason: request.reason?.trim() || undefined,
    },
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

export function createLeadClosureRequest(
  leadId: string,
  request: CreateLeadClosureRequestRequest,
) {
  return apiRequest<LeadClosureRequestResponse>(`/api/v1/leads/${leadId}/closure-requests`, {
    method: 'POST',
    body: {
      requestedStatus: request.requestedStatus,
      reason: request.reason.trim(),
    },
  })
}

export function reviewLeadClosureRequest(
  leadId: string,
  requestId: string,
  request: ReviewLeadClosureRequestRequest,
) {
  return apiRequest<LeadDetailResponse>(`/api/v1/leads/${leadId}/closure-requests/${requestId}`, {
    method: 'PATCH',
    body: {
      decision: request.decision,
      reviewerNote: request.reviewerNote?.trim() || undefined,
    },
  })
}

export function createLead(request: CreateLeadRequest) {
  return apiRequest<LeadDetailResponse>('/api/v1/leads', {
    method: 'POST',
    body: request,
  })
}
