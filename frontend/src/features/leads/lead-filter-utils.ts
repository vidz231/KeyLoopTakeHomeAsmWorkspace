import type { LeadFilters } from '@/features/leads/types'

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
