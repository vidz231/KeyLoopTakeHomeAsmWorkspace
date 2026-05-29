import type { LeadPriority, LeadStatus } from '@/features/leads/types'

export function fullName(firstName: string, lastName: string) {
  return `${firstName} ${lastName}`.trim()
}

export function vehicleName(make: string, model: string, year?: number | null) {
  return [year, make, model].filter(Boolean).join(' ')
}

export function labelize(value: string) {
  return value
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ')
}

export function shortDateTime(value?: string | null) {
  if (!value) {
    return 'Not set'
  }
  return new Intl.DateTimeFormat('en-GB', {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(value))
}

export function relativeReceived(value: string) {
  const received = new Date(value).getTime()
  const now = Date.now()
  const diffHours = Math.round((now - received) / 3_600_000)
  if (diffHours <= 0) {
    return 'Just now'
  }
  if (diffHours < 24) {
    return `${diffHours}h ago`
  }
  return `${Math.round(diffHours / 24)}d ago`
}

export function statusTone(status: LeadStatus) {
  if (status === 'NEW') {
    return 'text-blue-700 border-blue-200 bg-blue-50'
  }
  if (status === 'CONTACTED' || status === 'QUALIFIED' || status === 'APPOINTMENT_SET') {
    return 'text-emerald-700 border-emerald-200 bg-emerald-50'
  }
  return 'text-muted-foreground border-border bg-muted'
}

export function priorityTone(priority: LeadPriority) {
  if (priority === 'URGENT' || priority === 'HIGH') {
    return 'text-red-700 border-red-200 bg-red-50'
  }
  if (priority === 'NORMAL') {
    return 'text-amber-700 border-amber-200 bg-amber-50'
  }
  return 'text-emerald-700 border-emerald-200 bg-emerald-50'
}
