import { Badge } from '@/components/ui/badge'
import { labelize, priorityTone, statusTone } from '@/lib/format'
import type { LeadPriority, LeadStatus } from '@/features/leads/types'

export function StatusBadge({ status }: { status: LeadStatus }) {
  return (
    <Badge className={statusTone(status)} variant="outline">
      {labelize(status)}
    </Badge>
  )
}

export function PriorityBadge({ priority }: { priority: LeadPriority }) {
  return (
    <Badge className={priorityTone(priority)} variant="outline">
      {labelize(priority)}
    </Badge>
  )
}
