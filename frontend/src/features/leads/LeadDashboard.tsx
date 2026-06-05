import { useEffect } from 'react'
import { AlertCircleIcon, RefreshCcwIcon } from 'lucide-react'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetHeader,
  SheetTitle,
} from '@/components/ui/sheet'
import { Skeleton } from '@/components/ui/skeleton'
import type { CurrentUserResponse, LeadDetailResponse, LeadFilters, LeadStatus } from '@/features/leads/types'
import { CreateLeadDialog } from './components/CreateLeadDialog'
import { LeadDetailPanel } from './components/LeadDetailPanel'
import { LeadFiltersBar } from './components/LeadFiltersBar'
import { LeadTable } from './components/LeadTable'
import { SummaryCards } from './components/SummaryCards'
import type { LeadDashboardHistoryMode } from './lead-dashboard-url-state'
import { DEFAULT_LEAD_FILTERS } from './lead-filter-utils'
import { useLeadDashboard, useLeadDetail, useLeadMutations, useLeadNotifications } from './hooks/useLeadDashboard'
import { useLeadRealtime } from './hooks/useLeadRealtime'

type LeadDashboardProps = {
  currentUser: CurrentUserResponse
  filters: LeadFilters
  onFiltersChange: (filters: LeadFilters | ((current: LeadFilters) => LeadFilters)) => void
  selectedLeadId?: string
  onSelectedLeadChange: (leadId?: string, mode?: LeadDashboardHistoryMode) => void
}

export function LeadDashboard({
  currentUser,
  filters,
  onFiltersChange,
  selectedLeadId,
  onSelectedLeadChange,
}: LeadDashboardProps) {
  const dashboard = useLeadDashboard(filters)
  const mutations = useLeadMutations()
  useLeadNotifications(currentUser.id)

  const leads = dashboard.leads.data
  const leadItems = leads?.items ?? []
  const selectedLeadIsVisible = selectedLeadId
    ? leadItems.some((lead) => lead.id === selectedLeadId)
    : false
  const visibleSelectedLeadId = selectedLeadId && !selectedLeadIsVisible
    ? leadItems[0]?.id
    : selectedLeadId
  const detail = useLeadDetail(selectedLeadId)
  useLeadRealtime(selectedLeadId ?? visibleSelectedLeadId)

  useEffect(() => {
    if (!selectedLeadId || !leads) {
      return
    }

    const selectedLeadIsVisible = leads.items.some((lead) => lead.id === selectedLeadId)
    if (selectedLeadIsVisible) {
      return
    }

    onSelectedLeadChange(undefined, 'replace')
  }, [leads, onSelectedLeadChange, selectedLeadId])

  const effectiveCurrentUser = dashboard.currentUser.data ?? currentUser
  const canAssign =
    effectiveCurrentUser.role === 'MANAGER' || effectiveCurrentUser.role === 'ADMIN'
  const canUpdateStatus = canAssign
  const canReviewClosure = canAssign
  const canRequestClosure = effectiveCurrentUser.role === 'SALES'
  const isAnyMutationPending =
    mutations.updateStatus.isPending ||
    mutations.assign.isPending ||
    mutations.activity.isPending ||
    mutations.requestClosure.isPending ||
    mutations.reviewClosure.isPending ||
    mutations.create.isPending
  const openLeadDetail = (leadId: string) => {
    onSelectedLeadChange(leadId)
  }
  const clearFilters = () => onFiltersChange(DEFAULT_LEAD_FILTERS)
  const showDueFollowUps = () => onFiltersChange((current) => ({
    ...current,
    followUpDue: true,
    closurePending: undefined,
    page: 0,
  }))
  const showPendingClosureRequests = () => onFiltersChange((current) => ({
    ...current,
    closurePending: true,
    followUpDue: undefined,
    page: 0,
  }))
  const handleDetailSheetOpenChange = (isOpen: boolean) => {
    if (!isOpen && selectedLeadId) {
      onSelectedLeadChange(undefined)
    }
  }

  if (dashboard.leads.isError || dashboard.referenceData.isError || dashboard.summary.isError) {
    return (
      <Alert variant="destructive">
        <AlertCircleIcon />
        <AlertTitle>Dashboard failed to load</AlertTitle>
        <AlertDescription>
          Check that the Spring Boot backend is running on port 8080 and the selected persona has API access.
        </AlertDescription>
      </Alert>
    )
  }

  return (
    <div className="flex flex-col gap-5">
      <div className="flex flex-col justify-between gap-3 md:flex-row md:items-center">
        <div className="flex flex-col gap-1">
          <h1 className="text-2xl font-semibold tracking-normal">Lead Inbox</h1>
          <p className="text-sm text-muted-foreground">
            {effectiveCurrentUser.dealership.name} · {effectiveCurrentUser.displayName}
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="outline"
            onClick={() => {
              dashboard.leads.refetch()
              dashboard.summary.refetch()
              if (selectedLeadId) {
                detail.refetch()
              }
            }}
          >
            <RefreshCcwIcon data-icon="inline-start" />
            Refresh
          </Button>
          <CreateLeadDialog
            referenceData={dashboard.referenceData.data}
            isBusy={mutations.create.isPending}
            onCreateLead={(request) => mutations.create.mutate(request)}
          />
        </div>
      </div>

      <SummaryCards
        summary={dashboard.summary.data}
        isLoading={dashboard.summary.isLoading}
        onFollowUpsDueClick={showDueFollowUps}
        onClosureRequestsPendingClick={showPendingClosureRequests}
      />

      <section className="flex min-w-0 flex-col gap-0">
        <div className="overflow-hidden rounded-lg border bg-card">
          <LeadFiltersBar
            filters={filters}
            referenceData={dashboard.referenceData.data}
            onChange={onFiltersChange}
            onClearFilters={clearFilters}
          />
          {dashboard.leads.isLoading ? (
            <div className="flex flex-col gap-3 p-4">
              <Skeleton className="h-12 w-full" />
              <Skeleton className="h-12 w-full" />
              <Skeleton className="h-12 w-full" />
            </div>
          ) : (
            <LeadTable
              leads={leads}
              selectedLeadId={visibleSelectedLeadId}
              onSelectLead={onSelectedLeadChange}
              onViewLead={openLeadDetail}
              onClearFilters={clearFilters}
              filters={filters}
              onPageChange={(page) => onFiltersChange((current) => ({ ...current, page }))}
            />
          )}
        </div>
      </section>

      <Sheet open={Boolean(selectedLeadId)} onOpenChange={handleDetailSheetOpenChange}>
        <SheetContent className="max-w-full p-0 sm:max-w-xl">
          <SheetHeader className="sr-only">
            <SheetTitle>Lead detail</SheetTitle>
            <SheetDescription>
              Inspect and update customer, vehicle, assignment, status, and activity details.
            </SheetDescription>
          </SheetHeader>
          {detail.isError ? (
            <Alert variant="destructive" className="m-4">
              <AlertCircleIcon />
              <AlertTitle>Lead detail failed to load</AlertTitle>
              <AlertDescription>
                Refresh the dashboard and try opening the lead again.
              </AlertDescription>
            </Alert>
          ) : detail.isLoading || (detail.isFetching && !detail.data) ? (
            <output
              aria-label="Loading lead detail"
              className="flex flex-col gap-3 p-4 pt-12"
            >
              <Skeleton className="h-16 w-full" />
              <Skeleton className="h-24 w-full" />
              <Skeleton className="h-32 w-full" />
            </output>
          ) : (
            <LeadDetailPanel
              lead={detail.data as LeadDetailResponse | undefined}
              referenceData={dashboard.referenceData.data}
              canAssign={canAssign}
              canUpdateStatus={canUpdateStatus}
              canRequestClosure={canRequestClosure}
              canReviewClosure={canReviewClosure}
              isBusy={isAnyMutationPending}
              className="overflow-visible rounded-none py-0 ring-0 [&_[data-slot=card-header]]:pr-12"
              onStatusChange={(leadId, status: LeadStatus, reason?: string) =>
                mutations.updateStatus.mutate({ leadId, request: { status, reason } })
              }
              onAssign={(leadId, assignedToUserId) =>
                mutations.assign.mutate({ leadId, assignedToUserId })
              }
              onLogActivity={(leadId, request) => mutations.activity.mutate({ leadId, request })}
              onRequestClosure={(leadId, request) =>
                mutations.requestClosure.mutate({ leadId, request })
              }
              onReviewClosure={(leadId, requestId, request) =>
                mutations.reviewClosure.mutate({ leadId, requestId, request })
              }
            />
          )}
        </SheetContent>
      </Sheet>
    </div>
  )
}
