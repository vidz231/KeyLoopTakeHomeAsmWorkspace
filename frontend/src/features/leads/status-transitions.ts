import type { EnumOptionResponse, LeadStatus } from './types'

const validNextStatuses: Record<LeadStatus, LeadStatus[]> = {
  NEW: ['CONTACTED', 'CLOSED_LOST'],
  CONTACTED: ['QUALIFIED', 'CLOSED_LOST'],
  QUALIFIED: ['APPOINTMENT_SET', 'CLOSED_LOST'],
  APPOINTMENT_SET: ['CLOSED_WON', 'CLOSED_LOST'],
  CLOSED_WON: [],
  CLOSED_LOST: [],
}

export function statusOptionsForLead(
  currentStatus: LeadStatus,
  statusOptions: EnumOptionResponse[],
) {
  const allowedStatuses = new Set<LeadStatus>([
    currentStatus,
    ...validNextStatuses[currentStatus],
  ])
  return statusOptions.filter((status) => allowedStatuses.has(status.value as LeadStatus))
}
