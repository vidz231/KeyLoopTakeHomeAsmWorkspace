import { SearchIcon, XIcon } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Input } from '@/components/ui/input'
import { labelize } from '@/lib/format'
import { hasActiveLeadFilters } from '@/features/leads/lead-filter-utils'
import type { LeadFilters, LeadStatus, ReferenceDataResponse } from '@/features/leads/types'
import { OptionSelect } from './OptionSelect'

type LeadFiltersBarProps = {
  filters: LeadFilters
  referenceData?: ReferenceDataResponse
  onChange: (filters: LeadFilters) => void
  onClearFilters: () => void
}

export function LeadFiltersBar({
  filters,
  referenceData,
  onChange,
  onClearFilters,
}: LeadFiltersBarProps) {
  const update = (patch: Partial<LeadFilters>) => onChange({ ...filters, ...patch, page: 0 })
  const hasActiveFilters = hasActiveLeadFilters(filters)

  return (
    <div className="flex flex-col gap-3 border-b p-4">
      <div className="grid gap-3 md:grid-cols-4 xl:grid-cols-[repeat(4,minmax(130px,1fr))_minmax(220px,1.4fr)_minmax(150px,0.8fr)_minmax(170px,0.9fr)_auto]">
        <OptionSelect
          label="Status"
          value={filters.status}
          options={(referenceData?.statuses ?? []).map((status) => ({
            value: status.value,
            label: status.label,
          }))}
          onChange={(status) => update({ status: status as LeadStatus | undefined })}
        />
        <OptionSelect
          label="Source"
          value={filters.sourceCode}
          options={(referenceData?.sources ?? []).map((source) => ({
            value: source.code,
            label: source.name,
          }))}
          onChange={(sourceCode) => update({ sourceCode })}
        />
        <OptionSelect
          label="Campaign"
          value={filters.campaignId}
          options={(referenceData?.campaigns ?? []).map((campaign) => ({
            value: campaign.id,
            label: campaign.name,
          }))}
          onChange={(campaignId) => update({ campaignId })}
        />
        <OptionSelect
          label="Assignee"
          value={filters.assignedUserId}
          options={(referenceData?.salesUsers ?? []).map((user) => ({
            value: user.id,
            label: user.displayName,
          }))}
          onChange={(assignedUserId) => update({ assignedUserId })}
        />
        <label className="flex flex-col gap-1">
          <span className="text-xs text-muted-foreground">Search</span>
          <span className="relative">
            <SearchIcon className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
            <Input
              className="bg-card pl-9"
              value={filters.q ?? ''}
              onChange={(event) => update({ q: event.target.value || undefined })}
              placeholder="Search leads..."
            />
          </span>
        </label>
        <label className="flex min-h-14 items-end gap-2 rounded-lg border bg-card px-3 py-2 text-sm">
          <Checkbox
            checked={Boolean(filters.followUpDue)}
            onClick={() => update({ followUpDue: filters.followUpDue ? undefined : true })}
          />
          <span>Due follow-ups</span>
        </label>
        <label className="flex min-h-14 items-end gap-2 rounded-lg border bg-card px-3 py-2 text-sm">
          <Checkbox
            checked={Boolean(filters.closurePending)}
            onClick={() => update({ closurePending: filters.closurePending ? undefined : true })}
          />
          <span>Pending closure</span>
        </label>
        <div className="flex items-end">
          <Button
            className="w-full"
            disabled={!hasActiveFilters}
            variant="outline"
            onClick={onClearFilters}
          >
            <XIcon data-icon="inline-start" />
            Clear filters
          </Button>
        </div>
      </div>
      <div className="text-xs text-muted-foreground">
        Showing {activeFilterLabel(filters)} leads for the selected persona.
      </div>
    </div>
  )
}

function activeFilterLabel(filters: LeadFilters) {
  if (filters.closurePending) {
    return 'pending closure'
  }
  if (filters.followUpDue) {
    return 'due follow-up'
  }
  return labelize(filters.status ?? 'all')
}
