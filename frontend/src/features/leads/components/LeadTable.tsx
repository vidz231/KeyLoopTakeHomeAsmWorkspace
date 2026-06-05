import { ChevronLeftIcon, ChevronRightIcon } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Checkbox } from '@/components/ui/checkbox'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { fullName, labelize, relativeReceived, shortDateTime, vehicleName } from '@/lib/format'
import type { LeadFilters, LeadSummaryResponse, PagedResponse } from '@/features/leads/types'
import { PriorityBadge, StatusBadge } from './StatusBadge'

type LeadTableProps = {
  leads?: PagedResponse<LeadSummaryResponse>
  selectedLeadId?: string
  onSelectLead: (leadId: string) => void
  onViewLead: (leadId: string) => void
  filters: LeadFilters
  onPageChange: (page: number) => void
}

export function LeadTable({
  leads,
  selectedLeadId,
  onSelectLead,
  onViewLead,
  filters,
  onPageChange,
}: LeadTableProps) {
  return (
    <Card className="overflow-hidden rounded-lg p-0">
      <div className="overflow-x-auto">
        <Table className="min-w-[1120px]">
          <TableHeader>
            <TableRow>
              <TableHead className="w-10">
                <Checkbox aria-label="Select all leads" />
              </TableHead>
              <TableHead>Lead</TableHead>
              <TableHead>Vehicle</TableHead>
              <TableHead>Source</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Priority</TableHead>
              <TableHead>Assignee</TableHead>
              <TableHead>Last Activity</TableHead>
              <TableHead>Next Follow-up</TableHead>
              <TableHead className="text-right">Received</TableHead>
              <TableHead className="text-right">Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {(leads?.items ?? []).map((lead) => {
              const leadName = fullName(lead.customer.firstName, lead.customer.lastName)

              return (
                <TableRow
                  key={lead.id}
                  className={selectedLeadId === lead.id ? 'bg-blue-50/70' : undefined}
                  onClick={() => onSelectLead(lead.id)}
                >
                  <TableCell>
                    <Checkbox checked={selectedLeadId === lead.id} aria-label={`Select ${leadName}`} />
                  </TableCell>
                  <TableCell>
                    <div className="flex flex-col gap-0.5">
                      <span className="font-medium">
                        {leadName}
                      </span>
                      <span className="text-xs text-muted-foreground">
                        {lead.customer.email ?? lead.customer.phone ?? 'No contact'}
                      </span>
                    </div>
                  </TableCell>
                  <TableCell>{vehicleName(lead.vehicle.make, lead.vehicle.model, lead.vehicle.modelYear)}</TableCell>
                  <TableCell>{lead.source.name}</TableCell>
                  <TableCell>
                    <StatusBadge status={lead.status} />
                  </TableCell>
                  <TableCell>
                    <PriorityBadge priority={lead.priority} />
                  </TableCell>
                  <TableCell>{lead.activeAssignment?.assignedToDisplayName ?? 'Unassigned'}</TableCell>
                  <TableCell>
                    <div className="flex max-w-[220px] flex-col gap-0.5">
                      <span className="truncate text-sm">
                        {lead.lastActivity ? activityDisplayTitle(lead.lastActivity) : 'No activity'}
                      </span>
                      <span className="text-xs text-muted-foreground">
                        {lead.lastActivity ? shortDateTime(lead.lastActivity.occurredAt) : 'No timeline yet'}
                      </span>
                    </div>
                  </TableCell>
                  <TableCell className="text-muted-foreground">
                    {lead.nextFollowUpAt ? shortDateTime(lead.nextFollowUpAt) : 'Not scheduled'}
                  </TableCell>
                  <TableCell className="text-right text-muted-foreground">
                    {relativeReceived(lead.receivedAt)}
                  </TableCell>
                  <TableCell className="text-right">
                    <Button
                      variant="outline"
                      size="sm"
                      aria-label={`View details for ${leadName}`}
                      onClick={(event) => {
                        event.stopPropagation()
                        onViewLead(lead.id)
                      }}
                    >
                      View details
                    </Button>
                  </TableCell>
                </TableRow>
              )
            })}
          </TableBody>
        </Table>
      </div>
      <div className="flex items-center justify-between border-t px-4 py-3 text-sm">
        <span className="text-muted-foreground">
          Showing {(leads?.items.length ?? 0) > 0 ? filters.page * filters.limit + 1 : 0} to{' '}
          {filters.page * filters.limit + (leads?.items.length ?? 0)} of {leads?.totalItems ?? 0} leads
        </span>
        <div className="flex items-center gap-2">
          <Button
            size="icon"
            variant="outline"
            disabled={filters.page === 0}
            onClick={() => onPageChange(Math.max(0, filters.page - 1))}
            aria-label="Previous page"
          >
            <ChevronLeftIcon />
          </Button>
          <span className="rounded-md border px-3 py-1 text-sm">{filters.page + 1}</span>
          <Button
            size="icon"
            variant="outline"
            disabled={!leads?.hasMore}
            onClick={() => onPageChange(filters.page + 1)}
            aria-label="Next page"
          >
            <ChevronRightIcon />
          </Button>
        </div>
      </div>
    </Card>
  )
}

function activityDisplayTitle(activity: LeadSummaryResponse['lastActivity']) {
  if (activity?.type === 'STATUS_CHANGE' && activity.previousStatus && activity.newStatus) {
    return `Status changed from ${labelize(activity.previousStatus)} to ${labelize(activity.newStatus)}`
  }
  return activity?.summary
}
