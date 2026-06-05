import { ChevronLeftIcon, ChevronRightIcon, EyeIcon, SearchXIcon, XIcon } from 'lucide-react'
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
import { hasActiveLeadFilters } from '@/features/leads/lead-filter-utils'
import type { LeadFilters, LeadSummaryResponse, PagedResponse } from '@/features/leads/types'
import { PriorityBadge, StatusBadge } from './StatusBadge'

type LeadTableProps = {
  leads?: PagedResponse<LeadSummaryResponse>
  selectedLeadId?: string
  onSelectLead: (leadId: string) => void
  onViewLead: (leadId: string) => void
  onClearFilters: () => void
  filters: LeadFilters
  onPageChange: (page: number) => void
}

export function LeadTable({
  leads,
  selectedLeadId,
  onSelectLead,
  onViewLead,
  onClearFilters,
  filters,
  onPageChange,
}: LeadTableProps) {
  const items = leads?.items ?? []
  const hasLeads = items.length > 0
  const hasActiveFilters = hasActiveLeadFilters(filters)

  return (
    <Card className="overflow-hidden rounded-lg p-0">
      {hasLeads ? (
        <>
          <div className="hidden overflow-x-auto md:block">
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
                {items.map((lead) => {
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
                          <span className="font-medium">{leadName}</span>
                          <span className="text-xs text-muted-foreground">
                            {lead.customer.email ?? lead.customer.phone ?? 'No contact'}
                          </span>
                        </div>
                      </TableCell>
                      <TableCell>{vehicleName(lead.vehicle.make, lead.vehicle.model, lead.vehicle.modelYear)}</TableCell>
                      <TableCell>{lead.source.name}</TableCell>
                      <TableCell>
                        <div className="flex flex-col items-start gap-1">
                          <StatusBadge status={lead.status} />
                          {lead.pendingClosureRequest && (
                            <span className="rounded-md border border-amber-200 bg-amber-50 px-2 py-0.5 text-xs text-amber-800">
                              Pending Closure
                            </span>
                          )}
                        </div>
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
                        <FollowUpCell lead={lead} />
                      </TableCell>
                      <TableCell className="text-right text-muted-foreground">
                        {relativeReceived(lead.receivedAt)}
                      </TableCell>
                      <TableCell className="text-right">
                        <ViewDetailsButton leadName={leadName} leadId={lead.id} onViewLead={onViewLead} />
                      </TableCell>
                    </TableRow>
                  )
                })}
              </TableBody>
            </Table>
          </div>
          <div className="divide-y md:hidden" data-testid="mobile-lead-list">
            {items.map((lead) => (
              <MobileLeadCard
                key={lead.id}
                lead={lead}
                isSelected={selectedLeadId === lead.id}
                onSelectLead={onSelectLead}
                onViewLead={onViewLead}
              />
            ))}
          </div>
        </>
      ) : (
        <LeadEmptyState
          hasActiveFilters={hasActiveFilters}
          onClearFilters={onClearFilters}
        />
      )}
      <div className="flex items-center justify-between border-t px-4 py-3 text-sm">
        <span className="text-muted-foreground">
          {leadRangeLabel(filters, items.length, leads?.totalItems ?? 0)}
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

function activityDisplayTitle(activity: NonNullable<LeadSummaryResponse['lastActivity']>) {
  if (activity.type === 'STATUS_CHANGE' && activity.previousStatus && activity.newStatus) {
    return `Status changed from ${labelize(activity.previousStatus)} to ${labelize(activity.newStatus)}`
  }
  return activity.summary
}

type ViewDetailsButtonProps = {
  leadName: string
  leadId: string
  onViewLead: (leadId: string) => void
}

function ViewDetailsButton({ leadName, leadId, onViewLead }: ViewDetailsButtonProps) {
  return (
    <Button
      variant="outline"
      size="sm"
      aria-label={`View details for ${leadName}`}
      onClick={(event) => {
        event.stopPropagation()
        onViewLead(leadId)
      }}
    >
      <EyeIcon data-icon="inline-start" />
      View details
    </Button>
  )
}

type MobileLeadCardProps = {
  lead: LeadSummaryResponse
  isSelected: boolean
  onSelectLead: (leadId: string) => void
  onViewLead: (leadId: string) => void
}

function MobileLeadCard({ lead, isSelected, onSelectLead, onViewLead }: MobileLeadCardProps) {
  const leadName = fullName(lead.customer.firstName, lead.customer.lastName)

  return (
    <article
      className={`flex flex-col gap-3 p-4 ${isSelected ? 'bg-blue-50/70' : 'bg-card'}`}
      data-lead-mobile-card
    >
      <div className="flex items-start justify-between gap-3">
        <div className="flex min-w-0 items-start gap-3">
          <Checkbox
            checked={isSelected}
            aria-label={`Select ${leadName}`}
            onClick={() => onSelectLead(lead.id)}
          />
          <div className="min-w-0">
            <h3 className="truncate text-sm font-semibold">{leadName}</h3>
            <p className="truncate text-xs text-muted-foreground">
              {lead.customer.email ?? lead.customer.phone ?? 'No contact'}
            </p>
          </div>
        </div>
        <span className="shrink-0 text-xs text-muted-foreground">{relativeReceived(lead.receivedAt)}</span>
      </div>

      <div className="grid gap-3 text-sm">
        <div>
          <div className="text-xs text-muted-foreground">Vehicle</div>
          <div className="font-medium">
            {vehicleName(lead.vehicle.make, lead.vehicle.model, lead.vehicle.modelYear)}
          </div>
        </div>
        <div className="grid grid-cols-2 gap-3">
          <div>
            <div className="text-xs text-muted-foreground">Assignee</div>
            <div>{lead.activeAssignment?.assignedToDisplayName ?? 'Unassigned'}</div>
          </div>
          <div>
            <div className="text-xs text-muted-foreground">Source</div>
            <div>{lead.source.name}</div>
          </div>
        </div>
        <div className="grid grid-cols-2 gap-3">
          <div className="min-w-0">
            <div className="text-xs text-muted-foreground">Last Activity</div>
            <div className="truncate">
              {lead.lastActivity ? activityDisplayTitle(lead.lastActivity) : 'No activity'}
            </div>
            <div className="text-xs text-muted-foreground">
              {lead.lastActivity ? shortDateTime(lead.lastActivity.occurredAt) : 'No timeline yet'}
            </div>
          </div>
          <div>
            <div className="text-xs text-muted-foreground">Next Follow-up</div>
            <FollowUpCell lead={lead} />
          </div>
        </div>
      </div>

      <div className="flex flex-wrap items-center gap-2">
        <StatusBadge status={lead.status} />
        <PriorityBadge priority={lead.priority} />
        {lead.pendingClosureRequest && (
          <span className="rounded-md border border-amber-200 bg-amber-50 px-2 py-0.5 text-xs text-amber-800">
            Pending Closure
          </span>
        )}
      </div>

      <ViewDetailsButton leadName={leadName} leadId={lead.id} onViewLead={onViewLead} />
    </article>
  )
}

type LeadEmptyStateProps = {
  hasActiveFilters: boolean
  onClearFilters: () => void
}

function LeadEmptyState({ hasActiveFilters, onClearFilters }: LeadEmptyStateProps) {
  return (
    <div className="grid min-h-52 place-items-center px-4 py-10 text-center">
      <div className="flex max-w-sm flex-col items-center gap-3">
        <div className="grid size-11 place-items-center rounded-lg bg-muted text-muted-foreground">
          <SearchXIcon className="size-5" />
        </div>
        <div className="flex flex-col gap-1">
          <h3 className="text-base font-semibold">No leads found</h3>
          <p className="text-sm text-muted-foreground">
            {hasActiveFilters
              ? 'No leads match the current search or filters.'
              : 'No leads are available for the selected persona.'}
          </p>
        </div>
        {hasActiveFilters && (
          <Button variant="outline" onClick={onClearFilters}>
            <XIcon data-icon="inline-start" />
            Clear filters
          </Button>
        )}
      </div>
    </div>
  )
}

function FollowUpCell({ lead }: { lead: LeadSummaryResponse }) {
  const dueAt = lead.nextOpenFollowUp?.dueAt ?? lead.nextFollowUpAt
  if (!dueAt) {
    return <span>Not scheduled</span>
  }
  return (
    <span className="inline-flex flex-col gap-0.5">
      <span>{shortDateTime(dueAt)}</span>
      {lead.nextOpenFollowUp && (
        <span className="text-xs text-muted-foreground">{labelize(lead.nextOpenFollowUp.status)}</span>
      )}
    </span>
  )
}

function leadRangeLabel(filters: LeadFilters, itemCount: number, totalItems: number) {
  if (itemCount === 0) {
    return `Showing 0 of ${totalItems} leads`
  }

  return `Showing ${filters.page * filters.limit + 1} to ${
    filters.page * filters.limit + itemCount
  } of ${totalItems} leads`
}
