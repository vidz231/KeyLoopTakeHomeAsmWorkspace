import {
  CalendarClockIcon,
  CircleAlertIcon,
  PhoneCallIcon,
  UserRoundPlusIcon,
} from 'lucide-react'
import { Card, CardContent } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import type { DashboardSummaryResponse } from '@/features/leads/types'

type SummaryCardsProps = {
  summary?: DashboardSummaryResponse
  isLoading: boolean
}

const cards = [
  { key: 'newLeads', label: 'New', icon: CircleAlertIcon, tone: 'text-blue-700 bg-blue-50' },
  { key: 'contactedLeads', label: 'Contacted', icon: PhoneCallIcon, tone: 'text-emerald-700 bg-emerald-50' },
  { key: 'unassignedLeads', label: 'Unassigned', icon: UserRoundPlusIcon, tone: 'text-amber-700 bg-amber-50' },
  { key: 'followUpsDue', label: 'Follow-ups Due', icon: CalendarClockIcon, tone: 'text-violet-700 bg-violet-50' },
] as const

export function SummaryCards({ summary, isLoading }: SummaryCardsProps) {
  return (
    <section className="grid gap-3 md:grid-cols-2 xl:grid-cols-4" aria-label="Lead summary">
      {cards.map((card) => (
        <Card key={card.key} className="rounded-lg">
          <CardContent className="flex items-center justify-between p-4">
            <div className="flex flex-col gap-1">
              <span className="text-sm text-muted-foreground">{card.label}</span>
              {isLoading ? (
                <Skeleton className="h-8 w-16" />
              ) : (
                <span className="text-3xl font-semibold tabular-nums">
                  {summary?.[card.key] ?? 0}
                </span>
              )}
              <span className="text-xs text-muted-foreground">Scoped to current persona</span>
            </div>
            <div className={`grid size-12 place-items-center rounded-lg ${card.tone}`}>
              <card.icon className="size-5" />
            </div>
          </CardContent>
        </Card>
      ))}
    </section>
  )
}
