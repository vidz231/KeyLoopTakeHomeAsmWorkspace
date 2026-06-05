import type { LeadFilters } from '@/features/leads/types'

export const DEFAULT_LEAD_FILTERS: LeadFilters = {
  page: 0,
  limit: 10,
}

export function nextLeadFiltersForHeaderSearch(
  current: LeadFilters,
  search: string,
): LeadFilters {
  return {
    ...current,
    q: search || undefined,
    page: 0,
  }
}

export function hasActiveLeadFilters(filters: LeadFilters) {
  return Boolean(
    filters.status ||
      filters.sourceCode ||
      filters.campaignId ||
      filters.assignedUserId ||
      filters.followUpDue ||
      filters.closurePending ||
      filters.q,
  )
}
