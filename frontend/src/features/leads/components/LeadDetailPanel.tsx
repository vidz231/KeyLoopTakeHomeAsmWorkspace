import { useMemo, useState } from 'react'
import { MailIcon, PhoneIcon, SaveIcon } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Label } from '@/components/ui/label'
import {
  Select,
  SelectContent,
  SelectGroup,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { Separator } from '@/components/ui/separator'
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Textarea } from '@/components/ui/textarea'
import { fullName, labelize, shortDateTime, vehicleName } from '@/lib/format'
import { cn } from '@/lib/utils'
import type {
  CreateLeadActivityRequest,
  LeadActivityType,
  LeadDetailResponse,
  LeadStatus,
  ReferenceDataResponse,
} from '@/features/leads/types'
import { statusOptionsForLead } from '@/features/leads/status-transitions'
import { PriorityBadge, StatusBadge } from './StatusBadge'

type LeadDetailPanelProps = {
  lead?: LeadDetailResponse
  referenceData?: ReferenceDataResponse
  canAssign: boolean
  isBusy?: boolean
  className?: string
  onStatusChange: (leadId: string, status: LeadStatus, reason?: string) => void
  onAssign: (leadId: string, assignedToUserId: string) => void
  onLogActivity: (leadId: string, request: CreateLeadActivityRequest) => void
}

type StatusDraft = {
  leadId: string
  baseStatus: LeadStatus
  selectedStatus: LeadStatus
  reason: string
  error?: string
}

export function LeadDetailPanel({
  lead,
  referenceData,
  canAssign,
  isBusy,
  className,
  onStatusChange,
  onAssign,
  onLogActivity,
}: LeadDetailPanelProps) {
  const [activityType, setActivityType] = useState<LeadActivityType>('NOTE')
  const [summary, setSummary] = useState('')
  const [notes, setNotes] = useState('')
  const [summaryError, setSummaryError] = useState<string>()
  const [statusDraft, setStatusDraft] = useState<StatusDraft>()

  const allStatusOptions = referenceData?.statuses ?? []
  const activityOptions = useMemo(
    () => (referenceData?.activityTypes ?? []).filter((activity) => activity.value !== 'STATUS_CHANGE'),
    [referenceData?.activityTypes],
  )
  const effectiveActivityType: LeadActivityType = activityOptions.some((activity) => activity.value === activityType)
    ? activityType
    : ((activityOptions[0]?.value as LeadActivityType | undefined) ?? 'NOTE')
  const activeAssignee = lead?.activeAssignment?.assignedToUserId

  const orderedActivities = useMemo(
    () =>
      [...(lead?.activities ?? [])].sort((first, second) =>
        first.occurredAt.localeCompare(second.occurredAt),
      ),
    [lead?.activities],
  )

  if (!lead) {
    return (
      <Card className={cn('rounded-lg', className)}>
        <CardHeader>
          <CardTitle>Lead detail</CardTitle>
        </CardHeader>
        <CardContent className="text-sm text-muted-foreground">
          Select a lead to inspect customer, vehicle, assignment, and activity history.
        </CardContent>
      </Card>
    )
  }

  const activeStatusDraft =
    statusDraft?.leadId === lead.id && statusDraft.baseStatus === lead.status ? statusDraft : undefined
  const selectedStatus = activeStatusDraft?.selectedStatus ?? lead.status
  const statusReason = activeStatusDraft?.reason ?? ''
  const statusReasonError = activeStatusDraft?.error
  const statusOptions = statusOptionsForLead(lead.status, allStatusOptions)

  const updateStatusDraft = (changes: Partial<Omit<StatusDraft, 'leadId' | 'baseStatus'>>) => {
    setStatusDraft({
      leadId: lead.id,
      baseStatus: lead.status,
      selectedStatus,
      reason: statusReason,
      ...changes,
    })
  }

  const submitActivity = () => {
    if (!summary.trim()) {
      setSummaryError('Activity summary is required.')
      return
    }
    setSummaryError(undefined)
    onLogActivity(lead.id, {
      type: effectiveActivityType,
      summary: summary.trim(),
      notes: notes.trim() || undefined,
      occurredAt: new Date().toISOString(),
    })
    setSummary('')
    setNotes('')
  }

  const submitStatus = () => {
    if (selectedStatus === lead.status) {
      return
    }
    if (statusReason.length > 2000) {
      updateStatusDraft({ error: 'Status reason must be 2000 characters or fewer.' })
      return
    }
    onStatusChange(lead.id, selectedStatus, statusReason.trim() || undefined)
    updateStatusDraft({ error: undefined })
  }

  return (
    <Card className={cn('rounded-lg', className)}>
      <CardHeader className="flex flex-col gap-3 border-b">
        <div className="flex items-start justify-between gap-3">
          <div className="flex flex-col gap-2">
            <CardTitle>{fullName(lead.customer.firstName, lead.customer.lastName)}</CardTitle>
            <div className="flex flex-wrap gap-2">
              <PriorityBadge priority={lead.priority} />
              <StatusBadge status={lead.status} />
              <span className="rounded-md border px-2 py-0.5 text-xs text-muted-foreground">
                {lead.source.name}
              </span>
            </div>
          </div>
          <span className="text-xs text-muted-foreground">{shortDateTime(lead.receivedAt)}</span>
        </div>
        <div className="text-sm text-muted-foreground">{lead.campaign?.name ?? 'No campaign'}</div>
      </CardHeader>
      <CardContent className="flex flex-col gap-5 p-4">
        <section className="grid gap-4 text-sm sm:grid-cols-2">
          <div className="flex flex-col gap-1">
            <span className="text-xs text-muted-foreground">Vehicle Interest</span>
            <span className="font-medium">
              {vehicleName(lead.vehicle.make, lead.vehicle.model, lead.vehicle.modelYear)}
            </span>
            <span className="text-muted-foreground">VIN: {lead.vehicle.vin ?? 'Not provided'}</span>
          </div>
          <div className="flex flex-col gap-1">
            <span className="text-xs text-muted-foreground">Contact</span>
            <span className="inline-flex items-center gap-2">
              <MailIcon className="size-3.5 text-muted-foreground" />
              {lead.customer.email ?? 'No email'}
            </span>
            <span className="inline-flex items-center gap-2">
              <PhoneIcon className="size-3.5 text-muted-foreground" />
              {lead.customer.phone ?? 'No phone'}
            </span>
          </div>
        </section>

        <section className="rounded-lg bg-muted/40 p-3 text-sm">
          <div className="mb-1 text-xs font-medium text-muted-foreground">Inquiry Message</div>
          <p>{lead.inquiryMessage ?? 'No inquiry message provided.'}</p>
        </section>

        <section className="grid gap-3 text-sm sm:grid-cols-2">
          <div className="rounded-lg border p-3">
            <div className="mb-1 text-xs font-medium text-muted-foreground">Last Activity</div>
            <p className="font-medium">
              {lead.lastActivity ? activityDisplayTitle(lead.lastActivity) : 'No activity logged'}
            </p>
            <p className="text-xs text-muted-foreground">
              {lead.lastActivity ? shortDateTime(lead.lastActivity.occurredAt) : 'No timeline yet'}
            </p>
          </div>
          <div className="rounded-lg border p-3">
            <div className="mb-1 text-xs font-medium text-muted-foreground">Next Follow-up</div>
            <p className="font-medium">
              {lead.nextFollowUpAt ? shortDateTime(lead.nextFollowUpAt) : 'No follow-up scheduled'}
            </p>
          </div>
        </section>

        <section className="grid gap-3 sm:grid-cols-2">
          <label className="flex min-w-0 flex-col gap-1">
            <span className="text-xs text-muted-foreground">Status</span>
            <Select
              value={selectedStatus}
              onValueChange={(next) =>
                updateStatusDraft({ selectedStatus: String(next) as LeadStatus, error: undefined })
              }
              items={statusOptions.map((status) => ({ label: status.label, value: status.value }))}
            >
              <SelectTrigger className="w-full" aria-label="Lead status">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectGroup>
                  {statusOptions.map((status) => (
                    <SelectItem key={status.value} value={status.value}>
                      {status.label}
                    </SelectItem>
                  ))}
                </SelectGroup>
              </SelectContent>
            </Select>
          </label>
          <label className="flex min-w-0 flex-col gap-1">
            <span className="text-xs text-muted-foreground">Assign To</span>
            <Select
              value={activeAssignee ?? ''}
              onValueChange={(next) => onAssign(lead.id, String(next))}
              disabled={!canAssign}
              items={(referenceData?.salesUsers ?? []).map((user) => ({
                label: user.displayName,
                value: user.id,
              }))}
            >
              <SelectTrigger className="w-full" aria-label="Assign to">
                <SelectValue placeholder="Unassigned" />
              </SelectTrigger>
              <SelectContent>
                <SelectGroup>
                  {(referenceData?.salesUsers ?? []).map((user) => (
                    <SelectItem key={user.id} value={user.id}>
                      {user.displayName}
                    </SelectItem>
                  ))}
                </SelectGroup>
              </SelectContent>
            </Select>
          </label>
          <div className="flex flex-col gap-2 sm:col-span-2">
            <Label htmlFor="status-reason">Status reason</Label>
            <Textarea
              id="status-reason"
              aria-invalid={Boolean(statusReasonError)}
              value={statusReason}
              onChange={(event) => updateStatusDraft({ reason: event.target.value, error: undefined })}
              placeholder="Optional reason for status change"
            />
            {statusReasonError && (
              <span className="text-sm text-destructive" role="alert">
                {statusReasonError}
              </span>
            )}
            <Button
              className="w-full sm:self-end sm:w-auto"
              disabled={isBusy || selectedStatus === lead.status}
              onClick={submitStatus}
            >
              <SaveIcon data-icon="inline-start" />
              Save Status
            </Button>
          </div>
        </section>

        <Separator />

        <section className="flex flex-col gap-3">
          <h3 className="text-sm font-semibold">Activity Timeline</h3>
          <div className="flex flex-col gap-3">
            {orderedActivities.map((activity) => (
              <div key={activity.id} className="grid grid-cols-[10px_1fr] gap-3 text-sm">
                <span className="mt-1.5 size-2 rounded-full bg-primary" aria-hidden="true" />
                <div className="flex flex-col gap-0.5">
                  <span className="font-medium">{activityDisplayTitle(activity)}</span>
                  <span className="text-xs text-muted-foreground">
                    {labelize(activity.type)} · {shortDateTime(activity.occurredAt)} ·{' '}
                    {activity.actorDisplayName}
                  </span>
                  {activity.nextFollowUpAt && (
                    <span className="text-xs text-muted-foreground">
                      Next follow-up {shortDateTime(activity.nextFollowUpAt)}
                    </span>
                  )}
                  {activity.notes && <span className="text-muted-foreground">{activity.notes}</span>}
                </div>
              </div>
            ))}
          </div>
        </section>

        <Separator />

        <section className="flex flex-col gap-3">
          <h3 className="text-sm font-semibold">Log Activity</h3>
          <Tabs
            value={effectiveActivityType}
            onValueChange={(next) => setActivityType(String(next) as LeadActivityType)}
          >
            <TabsList>
              {activityOptions.map((activity) => (
                <TabsTrigger key={activity.value} value={activity.value}>
                  {activity.label}
                </TabsTrigger>
              ))}
            </TabsList>
          </Tabs>
          <div className="flex flex-col gap-2">
            <Label htmlFor="activity-summary">Summary</Label>
            <Textarea
              id="activity-summary"
              aria-invalid={Boolean(summaryError)}
              value={summary}
              onChange={(event) => setSummary(event.target.value)}
              placeholder="Add a follow-up note..."
            />
            {summaryError && (
              <span className="text-sm text-destructive" role="alert">
                {summaryError}
              </span>
            )}
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="activity-notes">Notes</Label>
            <Textarea
              id="activity-notes"
              value={notes}
              onChange={(event) => setNotes(event.target.value)}
              placeholder="Optional details"
            />
          </div>
          <Button className="w-full sm:self-end sm:w-auto" disabled={isBusy} onClick={submitActivity}>
            Log Activity
          </Button>
        </section>
      </CardContent>
    </Card>
  )
}

function activityDisplayTitle(activity: LeadDetailResponse['activities'][number]) {
  if (activity.type === 'STATUS_CHANGE' && activity.previousStatus && activity.newStatus) {
    return `Status changed from ${labelize(activity.previousStatus)} to ${labelize(activity.newStatus)}`
  }
  return activity.summary
}
