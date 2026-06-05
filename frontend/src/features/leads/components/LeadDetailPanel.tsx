import { useMemo, useState } from 'react'
import {
  CheckIcon,
  CheckCircleIcon,
  ClipboardListIcon,
  FileCheck2Icon,
  MailIcon,
  MessageSquarePlusIcon,
  PhoneIcon,
  XCircleIcon,
} from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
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
  CreateLeadClosureRequestRequest,
  LeadActivityType,
  LeadDetailResponse,
  LeadFollowUpResponse,
  ReviewLeadClosureRequestRequest,
  LeadStatus,
  ReferenceDataResponse,
} from '@/features/leads/types'
import { PriorityBadge, StatusBadge } from './StatusBadge'

type LeadDetailPanelProps = {
  lead?: LeadDetailResponse
  referenceData?: ReferenceDataResponse
  canAssign: boolean
  canUpdateStatus: boolean
  canRequestClosure?: boolean
  canReviewClosure?: boolean
  isBusy?: boolean
  className?: string
  onStatusChange: (leadId: string, status: LeadStatus, reason?: string) => void
  onAssign: (leadId: string, assignedToUserId: string) => void
  onLogActivity: (leadId: string, request: CreateLeadActivityRequest) => void
  onRequestClosure?: (leadId: string, request: CreateLeadClosureRequestRequest) => void
  onReviewClosure?: (
    leadId: string,
    requestId: string,
    request: ReviewLeadClosureRequestRequest,
  ) => void
}

const NO_FOLLOW_UP_COMPLETION = '__NO_FOLLOW_UP_COMPLETION__'

export function LeadDetailPanel({
  lead,
  referenceData,
  canAssign,
  canUpdateStatus,
  canRequestClosure = false,
  canReviewClosure = false,
  isBusy,
  className,
  onStatusChange,
  onAssign,
  onLogActivity,
  onRequestClosure = () => undefined,
  onReviewClosure = () => undefined,
}: LeadDetailPanelProps) {
  const allStatusOptions = referenceData?.statuses ?? []
  const activityOptions = referenceData?.activityTypes ?? []
  const activeAssignee = lead?.activeAssignment?.assignedToUserId

  const orderedActivities = useMemo(
    () =>
      [...(lead?.activities ?? [])].sort((first, second) =>
        first.occurredAt.localeCompare(second.occurredAt),
      ),
    [lead?.activities],
  )
  const orderedFollowUps = useMemo(
    () => [...(lead?.followUps ?? [])],
    [lead?.followUps],
  )
  const openFollowUps = orderedFollowUps.filter((followUp) => followUp.status === 'OPEN')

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
              {lead.nextOpenFollowUp ? shortDateTime(lead.nextOpenFollowUp.dueAt) : 'No follow-up scheduled'}
            </p>
            {lead.nextOpenFollowUp && (
              <p className="text-xs text-muted-foreground">{labelize(lead.nextOpenFollowUp.status)}</p>
            )}
          </div>
        </section>

        <section
          aria-label="Lead actions"
          className="flex flex-col gap-2 rounded-lg border p-3 sm:flex-row sm:items-center sm:justify-between"
        >
          <div className="flex items-center gap-2">
            <span className="text-xs text-muted-foreground">Current status</span>
            <StatusBadge status={lead.status} />
          </div>
          <div className="flex flex-wrap gap-2">
            {canUpdateStatus && (
              <ChangeLeadStatusDialog
                key={`${lead.id}-${lead.status}`}
                lead={lead}
                statusOptions={allStatusOptions}
                canUpdateStatus={canUpdateStatus}
                isBusy={isBusy}
                onStatusChange={onStatusChange}
              />
            )}
            {canRequestClosure && (
              <RequestCloseDialog
                key={`${lead.id}-${lead.pendingClosureRequest?.id ?? 'none'}`}
                lead={lead}
                isBusy={isBusy}
                onRequestClosure={onRequestClosure}
              />
            )}
            <LogActivityDialog
              lead={lead}
              activityOptions={activityOptions}
              openFollowUps={openFollowUps}
              isBusy={isBusy}
              onLogActivity={onLogActivity}
            />
          </div>
        </section>

        {lead.pendingClosureRequest && (
          <PendingClosureRequestPanel
            lead={lead}
            canReviewClosure={canReviewClosure}
            isBusy={isBusy}
            onReviewClosure={onReviewClosure}
          />
        )}

        <section className="grid gap-3">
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
        </section>

        <Separator />

        <section className="flex flex-col gap-3" aria-labelledby="follow-ups-heading">
          <h3 id="follow-ups-heading" className="text-sm font-semibold">
            Follow-ups
          </h3>
          {orderedFollowUps.length > 0 ? (
            <div className="flex flex-col gap-2">
              {orderedFollowUps.map((followUp) => (
                <FollowUpRow key={followUp.id} followUp={followUp} />
              ))}
            </div>
          ) : (
            <p className="text-sm text-muted-foreground">No follow-ups scheduled</p>
          )}
        </section>

        <Separator />

        <section className="flex flex-col gap-3" aria-labelledby="activity-timeline-heading">
          <h3 id="activity-timeline-heading" className="text-sm font-semibold">
            Activity Timeline
          </h3>
          <section
            aria-label="Activity Timeline entries"
            className="flex h-72 flex-col gap-3 overflow-y-auto pr-2"
            data-testid="activity-timeline-scroll"
          >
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
          </section>
        </section>
      </CardContent>
    </Card>
  )
}

type ChangeLeadStatusDialogProps = {
  lead: LeadDetailResponse
  statusOptions: ReferenceDataResponse['statuses']
  canUpdateStatus: boolean
  isBusy?: boolean
  onStatusChange: (leadId: string, status: LeadStatus, reason?: string) => void
}

type PendingStatusConfirmation = {
  status: LeadStatus
  reason?: string
}

type StatusDialogState = {
  open: boolean
  selectedStatus?: LeadStatus
  reason: string
  reasonError?: string
  pendingConfirmation?: PendingStatusConfirmation
}

const closedStatusDialogState: StatusDialogState = {
  open: false,
  reason: '',
}

function ChangeLeadStatusDialog({
  lead,
  statusOptions,
  canUpdateStatus,
  isBusy,
  onStatusChange,
}: ChangeLeadStatusDialogProps) {
  const [dialogState, setDialogState] = useState<StatusDialogState>(closedStatusDialogState)
  const allowedStatusOptions = statusOptions.length > 0
    ? statusOptions
    : [{ value: lead.status, label: labelize(lead.status) }]
  const selectedStatus = dialogState.selectedStatus ?? lead.status

  const handleOpenChange = (nextOpen: boolean) => {
    if (!canUpdateStatus) {
      setDialogState(closedStatusDialogState)
      return
    }
    setDialogState(nextOpen ? { open: true, reason: '' } : closedStatusDialogState)
  }

  const submitStatus = () => {
    if (!canUpdateStatus) {
      return
    }
    if (selectedStatus === lead.status) {
      setDialogState(closedStatusDialogState)
      return
    }
    if (dialogState.reason.length > 2000) {
      setDialogState((current) => ({
        ...current,
        reasonError: 'Status reason must be 2000 characters or fewer.',
      }))
      return
    }

    const trimmedReason = dialogState.reason.trim() || undefined
    if (isTerminalStatus(selectedStatus)) {
      setDialogState((current) => ({
        ...current,
        pendingConfirmation: { status: selectedStatus, reason: trimmedReason },
      }))
      return
    }

    onStatusChange(lead.id, selectedStatus, trimmedReason)
    setDialogState(closedStatusDialogState)
  }

  const confirmStatusChange = () => {
    if (!canUpdateStatus) {
      return
    }
    if (!dialogState.pendingConfirmation) {
      return
    }
    onStatusChange(
      lead.id,
      dialogState.pendingConfirmation.status,
      dialogState.pendingConfirmation.reason,
    )
    setDialogState(closedStatusDialogState)
  }

  return (
    <>
      <Dialog open={dialogState.open} onOpenChange={handleOpenChange}>
        <DialogTrigger render={<Button variant="outline" disabled={!canUpdateStatus} />}>
          <ClipboardListIcon data-icon="inline-start" />
          Change Status
        </DialogTrigger>
        <DialogContent className="sm:max-w-md">
          <DialogHeader>
            <DialogTitle>Change lead status</DialogTitle>
          </DialogHeader>
          <div className="flex flex-col gap-4">
            <label className="flex flex-col gap-2">
              <Label>Lead status</Label>
              <Select
                value={selectedStatus}
                onValueChange={(next) => {
                  if (!canUpdateStatus) {
                    return
                  }
                  setDialogState((current) => ({
                    ...current,
                    selectedStatus: String(next) as LeadStatus,
                    reasonError: undefined,
                  }))
                }}
                items={allowedStatusOptions.map((status) => ({
                  label: status.label,
                  value: status.value,
                }))}
                disabled={!canUpdateStatus}
              >
                <SelectTrigger className="w-full" aria-label="Lead status">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  <SelectGroup>
                    {allowedStatusOptions.map((status) => (
                      <SelectItem key={status.value} value={status.value}>
                        {status.label}
                      </SelectItem>
                    ))}
                  </SelectGroup>
                </SelectContent>
              </Select>
            </label>
            <div className="flex flex-col gap-2">
              <Label htmlFor="status-reason">Status reason</Label>
              <Textarea
                id="status-reason"
                aria-invalid={Boolean(dialogState.reasonError)}
                value={dialogState.reason}
                onChange={(event) => {
                  if (!canUpdateStatus) {
                    return
                  }
                  setDialogState((current) => ({
                    ...current,
                    reason: event.target.value,
                    reasonError: undefined,
                  }))
                }}
                placeholder="Optional reason for status change"
                disabled={!canUpdateStatus}
              />
              {dialogState.reasonError && (
                <span className="text-sm text-destructive" role="alert">
                  {dialogState.reasonError}
                </span>
              )}
            </div>
          </div>
          <DialogFooter>
            <Button
              disabled={!canUpdateStatus || isBusy || selectedStatus === lead.status}
              onClick={submitStatus}
            >
              <CheckIcon data-icon="inline-start" />
              Save Status
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
      <ConfirmStatusChangeDialog
        lead={lead}
        open={Boolean(dialogState.pendingConfirmation)}
        status={dialogState.pendingConfirmation?.status}
        isBusy={isBusy}
        onCancel={() =>
          setDialogState((current) => ({ ...current, pendingConfirmation: undefined }))
        }
        onConfirm={confirmStatusChange}
      />
    </>
  )
}

type ConfirmStatusChangeDialogProps = {
  lead: LeadDetailResponse
  open: boolean
  status?: LeadStatus
  isBusy?: boolean
  onCancel: () => void
  onConfirm: () => void
}

function ConfirmStatusChangeDialog({
  lead,
  open,
  status,
  isBusy,
  onCancel,
  onConfirm,
}: ConfirmStatusChangeDialogProps) {
  return (
    <Dialog open={open} onOpenChange={(nextOpen) => !nextOpen && onCancel()}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Confirm status change</DialogTitle>
          <DialogDescription>
            {fullName(lead.customer.firstName, lead.customer.lastName)} will be marked as{' '}
            {status ? labelize(status) : 'closed'}.
          </DialogDescription>
        </DialogHeader>
        <DialogFooter>
          <Button variant="outline" onClick={onCancel}>
            Cancel
          </Button>
          <Button disabled={isBusy} onClick={onConfirm}>
            Confirm Status Change
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}

type RequestCloseDialogProps = {
  lead: LeadDetailResponse
  isBusy?: boolean
  onRequestClosure: (leadId: string, request: CreateLeadClosureRequestRequest) => void
}

type RequestCloseDialogState = {
  open: boolean
  requestedStatus: Extract<LeadStatus, 'CLOSED_WON' | 'CLOSED_LOST'>
  reason: string
  reasonError?: string
}

const closedRequestCloseDialogState: RequestCloseDialogState = {
  open: false,
  requestedStatus: 'CLOSED_WON',
  reason: '',
}

function RequestCloseDialog({
  lead,
  isBusy,
  onRequestClosure,
}: RequestCloseDialogProps) {
  const [dialogState, setDialogState] = useState<RequestCloseDialogState>(closedRequestCloseDialogState)
  const hasPendingRequest = Boolean(lead.pendingClosureRequest)
  const isClosed = isTerminalStatus(lead.status)
  const disabled = isBusy || hasPendingRequest || isClosed

  const handleOpenChange = (nextOpen: boolean) => {
    setDialogState(nextOpen ? { ...closedRequestCloseDialogState, open: true } : closedRequestCloseDialogState)
  }

  const submitRequest = () => {
    const reason = dialogState.reason.trim()
    if (!reason) {
      setDialogState((current) => ({
        ...current,
        reasonError: 'Closure reason is required.',
      }))
      return
    }
    if (reason.length > 2000) {
      setDialogState((current) => ({
        ...current,
        reasonError: 'Closure reason must be 2000 characters or fewer.',
      }))
      return
    }
    onRequestClosure(lead.id, {
      requestedStatus: dialogState.requestedStatus,
      reason,
    })
    setDialogState(closedRequestCloseDialogState)
  }

  return (
    <Dialog open={dialogState.open} onOpenChange={handleOpenChange}>
      <DialogTrigger render={<Button variant="outline" disabled={disabled} />}>
        <FileCheck2Icon data-icon="inline-start" />
        Request Close
      </DialogTrigger>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Request lead closure</DialogTitle>
        </DialogHeader>
        <div className="flex flex-col gap-4">
          <label className="flex flex-col gap-2">
            <Label>Requested status</Label>
            <Select
              value={dialogState.requestedStatus}
              onValueChange={(next) =>
                setDialogState((current) => ({
                  ...current,
                  requestedStatus: String(next) as Extract<LeadStatus, 'CLOSED_WON' | 'CLOSED_LOST'>,
                }))
              }
              items={[
                { label: 'Closed Won', value: 'CLOSED_WON' },
                { label: 'Closed Lost', value: 'CLOSED_LOST' },
              ]}
            >
              <SelectTrigger className="w-full" aria-label="Requested status">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectGroup>
                  <SelectItem value="CLOSED_WON">Closed Won</SelectItem>
                  <SelectItem value="CLOSED_LOST">Closed Lost</SelectItem>
                </SelectGroup>
              </SelectContent>
            </Select>
          </label>
          <div className="flex flex-col gap-2">
            <Label htmlFor="closure-reason">Closure reason</Label>
            <Textarea
              id="closure-reason"
              aria-invalid={Boolean(dialogState.reasonError)}
              value={dialogState.reason}
              onChange={(event) =>
                setDialogState((current) => ({
                  ...current,
                  reason: event.target.value,
                  reasonError: undefined,
                }))
              }
              placeholder="Reason for manager review"
            />
            {dialogState.reasonError && (
              <span className="text-sm text-destructive" role="alert">
                {dialogState.reasonError}
              </span>
            )}
          </div>
        </div>
        <DialogFooter>
          <Button disabled={isBusy} onClick={submitRequest}>
            Submit Request
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}

type PendingClosureRequestPanelProps = {
  lead: LeadDetailResponse
  canReviewClosure: boolean
  isBusy?: boolean
  onReviewClosure: (
    leadId: string,
    requestId: string,
    request: ReviewLeadClosureRequestRequest,
  ) => void
}

function PendingClosureRequestPanel({
  lead,
  canReviewClosure,
  isBusy,
  onReviewClosure,
}: PendingClosureRequestPanelProps) {
  const request = lead.pendingClosureRequest
  const [reviewerNote, setReviewerNote] = useState('')
  if (!request) {
    return null
  }

  const review = (decision: ReviewLeadClosureRequestRequest['decision']) => {
    onReviewClosure(lead.id, request.id, {
      decision,
      reviewerNote: reviewerNote.trim() || undefined,
    })
    setReviewerNote('')
  }

  return (
    <section className="flex flex-col gap-3 rounded-lg border border-amber-200 bg-amber-50/50 p-3 text-sm">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div className="flex flex-col gap-1">
          <span className="text-xs font-medium text-muted-foreground">Pending Closure Request</span>
          <span className="font-medium">{labelize(request.requestedStatus)}</span>
          <span className="text-xs text-muted-foreground">
            {request.requestedByDisplayName} · {shortDateTime(request.createdAt)}
          </span>
        </div>
        <Badge variant="secondary">{labelize(request.status)}</Badge>
      </div>
      <p className="text-muted-foreground">{request.reason}</p>
      {canReviewClosure && (
        <div className="flex flex-col gap-2">
          <Label htmlFor="closure-reviewer-note">Reviewer note</Label>
          <Textarea
            id="closure-reviewer-note"
            value={reviewerNote}
            onChange={(event) => setReviewerNote(event.target.value)}
            placeholder="Optional note for the requester"
          />
          <div className="flex flex-wrap gap-2">
            <Button disabled={isBusy} onClick={() => review('APPROVE')}>
              <CheckCircleIcon data-icon="inline-start" />
              Approve
            </Button>
            <Button variant="outline" disabled={isBusy} onClick={() => review('REJECT')}>
              <XCircleIcon data-icon="inline-start" />
              Reject
            </Button>
          </div>
        </div>
      )}
    </section>
  )
}

type LogActivityDialogProps = {
  lead: LeadDetailResponse
  activityOptions: ReferenceDataResponse['activityTypes']
  openFollowUps: LeadFollowUpResponse[]
  isBusy?: boolean
  onLogActivity: (leadId: string, request: CreateLeadActivityRequest) => void
}

type ActivityDialogState = {
  open: boolean
  activityType?: LeadActivityType
  summary: string
  notes: string
  nextFollowUpAt: string
  completedFollowUpId?: string
  summaryError?: string
}

const closedActivityDialogState: ActivityDialogState = {
  open: false,
  summary: '',
  notes: '',
  nextFollowUpAt: '',
}

function LogActivityDialog({
  lead,
  activityOptions,
  openFollowUps,
  isBusy,
  onLogActivity,
}: LogActivityDialogProps) {
  const manualActivityOptions = useMemo(
    () => activityOptions.filter((activity) => activity.value !== 'STATUS_CHANGE'),
    [activityOptions],
  )
  const initialActivityType =
    (manualActivityOptions[0]?.value as LeadActivityType | undefined) ?? 'NOTE'
  const [dialogState, setDialogState] = useState<ActivityDialogState>(closedActivityDialogState)
  const activityType = dialogState.activityType ?? initialActivityType

  const effectiveActivityType: LeadActivityType = manualActivityOptions.some(
    (activity) => activity.value === activityType,
  )
    ? activityType
    : initialActivityType
  const effectiveCompletedFollowUpId = openFollowUps.some(
    (followUp) => followUp.id === dialogState.completedFollowUpId,
  )
    ? dialogState.completedFollowUpId
    : undefined

  const handleOpenChange = (nextOpen: boolean) => {
    setDialogState(
      nextOpen
        ? {
            open: true,
            activityType: initialActivityType,
            summary: '',
            notes: '',
            nextFollowUpAt: '',
          }
        : closedActivityDialogState,
    )
  }

  const submitActivity = () => {
    if (!dialogState.summary.trim()) {
      setDialogState((current) => ({
        ...current,
        summaryError: 'Activity summary is required.',
      }))
      return
    }
    onLogActivity(lead.id, {
      type: effectiveActivityType,
      summary: dialogState.summary.trim(),
      notes: dialogState.notes.trim() || undefined,
      occurredAt: new Date().toISOString(),
      nextFollowUpAt: datetimeLocalToIso(dialogState.nextFollowUpAt),
      completedFollowUpId: effectiveCompletedFollowUpId,
    })
    setDialogState(closedActivityDialogState)
  }

  return (
    <Dialog open={dialogState.open} onOpenChange={handleOpenChange}>
      <DialogTrigger render={<Button />}>
        <MessageSquarePlusIcon data-icon="inline-start" />
        Log Activity
      </DialogTrigger>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Log activity</DialogTitle>
        </DialogHeader>
        <div className="flex flex-col gap-4">
          <Tabs
            value={effectiveActivityType}
            onValueChange={(next) =>
              setDialogState((current) => ({
                ...current,
                activityType: String(next) as LeadActivityType,
              }))
            }
          >
            <TabsList>
              {manualActivityOptions.map((activity) => (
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
              aria-invalid={Boolean(dialogState.summaryError)}
              value={dialogState.summary}
              onChange={(event) =>
                setDialogState((current) => ({
                  ...current,
                  summary: event.target.value,
                  summaryError: undefined,
                }))
              }
              placeholder="Add a follow-up note..."
            />
            {dialogState.summaryError && (
              <span className="text-sm text-destructive" role="alert">
                {dialogState.summaryError}
              </span>
            )}
          </div>
          <div className="flex flex-col gap-2">
            <Label htmlFor="activity-notes">Notes</Label>
            <Textarea
              id="activity-notes"
              value={dialogState.notes}
              onChange={(event) =>
                setDialogState((current) => ({ ...current, notes: event.target.value }))
              }
              placeholder="Optional details"
            />
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            <label className="flex min-w-0 flex-col gap-1">
              <span className="text-xs text-muted-foreground">Complete follow-up</span>
              <Select
                value={effectiveCompletedFollowUpId ?? NO_FOLLOW_UP_COMPLETION}
                onValueChange={(next) =>
                  setDialogState((current) => ({
                    ...current,
                    completedFollowUpId:
                      next === NO_FOLLOW_UP_COMPLETION ? undefined : String(next),
                  }))
                }
                items={[
                  { label: 'None', value: NO_FOLLOW_UP_COMPLETION },
                  ...openFollowUps.map((followUp) => ({
                    label: shortDateTime(followUp.dueAt),
                    value: followUp.id,
                  })),
                ]}
                disabled={openFollowUps.length === 0}
              >
                <SelectTrigger className="w-full" aria-label="Complete follow-up">
                  <SelectValue placeholder="None" />
                </SelectTrigger>
                <SelectContent>
                  <SelectGroup>
                    <SelectItem value={NO_FOLLOW_UP_COMPLETION}>None</SelectItem>
                    {openFollowUps.map((followUp) => (
                      <SelectItem key={followUp.id} value={followUp.id}>
                        {shortDateTime(followUp.dueAt)}
                      </SelectItem>
                    ))}
                  </SelectGroup>
                </SelectContent>
              </Select>
            </label>
            <div className="flex flex-col gap-2">
              <Label htmlFor="next-follow-up-at">Next follow-up</Label>
              <Input
                id="next-follow-up-at"
                type="datetime-local"
                value={dialogState.nextFollowUpAt}
                onChange={(event) =>
                  setDialogState((current) => ({
                    ...current,
                    nextFollowUpAt: event.target.value,
                  }))
                }
              />
            </div>
          </div>
        </div>
        <DialogFooter>
          <Button disabled={isBusy} onClick={submitActivity}>
            Save Activity
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}

function FollowUpRow({ followUp }: { followUp: LeadFollowUpResponse }) {
  return (
    <div className="flex items-start justify-between gap-3 rounded-lg border p-3 text-sm">
      <div className="flex min-w-0 flex-col gap-1">
        <span className="font-medium">{shortDateTime(followUp.dueAt)}</span>
        {followUp.completedAt && (
          <span className="text-xs text-muted-foreground">
            Completed {shortDateTime(followUp.completedAt)}
            {followUp.completedByDisplayName ? ` · ${followUp.completedByDisplayName}` : ''}
          </span>
        )}
      </div>
      <Badge variant={followUp.status === 'OPEN' ? 'secondary' : 'outline'}>
        {labelize(followUp.status)}
      </Badge>
    </div>
  )
}

function activityDisplayTitle(activity: LeadDetailResponse['activities'][number]) {
  if (activity.type === 'STATUS_CHANGE' && activity.previousStatus && activity.newStatus) {
    return `Status changed from ${labelize(activity.previousStatus)} to ${labelize(activity.newStatus)}`
  }
  return activity.summary
}

function isTerminalStatus(status: LeadStatus) {
  return status === 'CLOSED_WON' || status === 'CLOSED_LOST'
}

function datetimeLocalToIso(value: string) {
  if (!value) {
    return undefined
  }
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? undefined : date.toISOString()
}
