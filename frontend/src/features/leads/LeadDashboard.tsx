import { useMemo, useState } from 'react'
import { AlertCircleIcon, RefreshCcwIcon } from 'lucide-react'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import type { CurrentUserResponse, LeadDetailResponse, LeadFilters, LeadStatus } from '@/features/leads/types'
import { CreateLeadDialog } from './components/CreateLeadDialog'
import { LeadDetailPanel } from './components/LeadDetailPanel'
import { LeadFiltersBar } from './components/LeadFiltersBar'
import { LeadTable } from './components/LeadTable'
import { SummaryCards } from './components/SummaryCards'
import { useLeadDashboard, useLeadDetail, useLeadMutations, useLeadNotifications } from './hooks/useLeadDashboard'
import { useLeadRealtime } from './hooks/useLeadRealtime'

type LeadDashboardProps = {
  currentUser: CurrentUserResponse
}

const initialFilters: LeadFilters = {
  page: 0,
  limit: 10,
}

export function LeadDashboard({ currentUser }: LeadDashboardProps) {
  const [filters, setFilters] = useState<LeadFilters>(initialFilters)
  const [selectedLeadId, setSelectedLeadId] = useState<string>()
  const dashboard = useLeadDashboard(filters)
  const mutations = useLeadMutations()
  useLeadNotifications(currentUser.id)

  const leads = dashboard.leads.data
  const effectiveSelectedLeadId = useMemo(
    () =>
      leads?.items.some((lead) => lead.id === selectedLeadId)
        ? selectedLeadId
        : leads?.items[0]?.id,
    [leads?.items, selectedLeadId],
  )
  const detail = useLeadDetail(effectiveSelectedLeadId)
  useLeadRealtime(effectiveSelectedLeadId)

  const effectiveCurrentUser = dashboard.currentUser.data ?? currentUser
  const canAssign =
    effectiveCurrentUser.role === 'MANAGER' || effectiveCurrentUser.role === 'ADMIN'
  const isAnyMutationPending =
    mutations.updateStatus.isPending ||
    mutations.assign.isPending ||
    mutations.activity.isPending ||
    mutations.create.isPending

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
              detail.refetch()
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

      <SummaryCards summary={dashboard.summary.data} isLoading={dashboard.summary.isLoading} />

      <div className="grid gap-5 xl:grid-cols-[minmax(0,1fr)_430px]">
        <section className="flex min-w-0 flex-col gap-0">
          <div className="overflow-hidden rounded-lg border bg-card">
            <LeadFiltersBar
              filters={filters}
              referenceData={dashboard.referenceData.data}
              onChange={setFilters}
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
                selectedLeadId={effectiveSelectedLeadId}
                onSelectLead={setSelectedLeadId}
                filters={filters}
                onPageChange={(page) => setFilters((current) => ({ ...current, page }))}
              />
            )}
          </div>
        </section>

        <aside className="min-w-0">
          <LeadDetailPanel
            lead={detail.data as LeadDetailResponse | undefined}
            referenceData={dashboard.referenceData.data}
            canAssign={canAssign}
            isBusy={isAnyMutationPending}
            onStatusChange={(leadId, status: LeadStatus) =>
              mutations.updateStatus.mutate({ leadId, status })
            }
            onAssign={(leadId, assignedToUserId) =>
              mutations.assign.mutate({ leadId, assignedToUserId })
            }
            onLogActivity={(leadId, request) => mutations.activity.mutate({ leadId, request })}
          />
        </aside>
      </div>
    </div>
  )
}
