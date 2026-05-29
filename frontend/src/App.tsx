import { useMemo, useState } from 'react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { AppShell } from '@/components/layout/AppShell'
import { Toaster } from '@/components/ui/sonner'
import { TooltipProvider } from '@/components/ui/tooltip'
import { LeadDashboard } from '@/features/leads/LeadDashboard'
import { PERSONAS } from '@/features/leads/types'

export default function App() {
  const [personaId, setPersonaId] = useState(PERSONAS[0].id)
  const queryClient = useMemo(
    () =>
      new QueryClient({
        defaultOptions: {
          queries: {
            refetchOnWindowFocus: false,
            retry: 1,
          },
        },
      }),
    [],
  )
  const persona = PERSONAS.find((item) => item.id === personaId) ?? PERSONAS[0]

  return (
    <QueryClientProvider client={queryClient}>
      <TooltipProvider>
        <AppShell
          personas={PERSONAS}
          personaId={persona.id}
          onPersonaChange={setPersonaId}
          apiOk={persona.role !== 'WEBSITE_INTEGRATION'}
        >
          <LeadDashboard persona={persona} />
        </AppShell>
        <Toaster />
      </TooltipProvider>
    </QueryClientProvider>
  )
}
