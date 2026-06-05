import { useEffect, useMemo, useState } from 'react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { AppShell } from '@/components/layout/AppShell'
import { Toaster } from '@/components/ui/sonner'
import { Skeleton } from '@/components/ui/skeleton'
import { TooltipProvider } from '@/components/ui/tooltip'
import { AuthScreen } from '@/features/auth/AuthScreen'
import { LeadDashboard } from '@/features/leads/LeadDashboard'
import { useLeadDashboardUrlState } from '@/features/leads/lead-dashboard-url-state'
import { nextLeadFiltersForHeaderSearch } from '@/features/leads/lead-filter-utils'
import type { CurrentUserResponse, LoginRequest } from '@/features/leads/types'
import { clearCsrfToken } from '@/lib/api-client'
import { login, logout } from '@/services/auth-service'
import { fetchCurrentUser } from '@/services/reference-data-service'

export default function App() {
  const [currentUser, setCurrentUser] = useState<CurrentUserResponse | null>()
  const {
    state: leadDashboardState,
    setFilters: setLeadFilters,
    setLeadId,
    reset: resetLeadDashboardState,
  } = useLeadDashboardUrlState()
  const leadFilters = leadDashboardState.filters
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

  useEffect(() => {
    let isMounted = true
    fetchCurrentUser()
      .then((user) => {
        if (isMounted) {
          setCurrentUser(user)
        }
      })
      .catch(() => {
        if (isMounted) {
          setCurrentUser(null)
        }
      })
    return () => {
      isMounted = false
    }
  }, [])

  useEffect(() => {
    const onUnauthorized = () => {
      clearCsrfToken()
      queryClient.clear()
      resetLeadDashboardState()
      setCurrentUser(null)
    }
    window.addEventListener('keyloop:unauthorized', onUnauthorized)
    return () => window.removeEventListener('keyloop:unauthorized', onUnauthorized)
  }, [queryClient, resetLeadDashboardState])

  async function handleLogin(request: LoginRequest) {
    const user = await login(request)
    queryClient.clear()
    resetLeadDashboardState()
    setCurrentUser(user)
  }

  async function handleLogout() {
    await logout().catch(() => undefined)
    queryClient.clear()
    resetLeadDashboardState()
    setCurrentUser(null)
  }

  function handleHeaderSearchChange(search: string) {
    setLeadFilters((current) => nextLeadFiltersForHeaderSearch(current, search))
  }

  return (
    <QueryClientProvider client={queryClient}>
      <TooltipProvider>
        {currentUser === undefined ? (
          <main className="grid min-h-screen place-items-center bg-background p-6">
            <div className="grid w-full max-w-sm gap-3">
              <Skeleton className="h-10 w-44" />
              <Skeleton className="h-10 w-full" />
              <Skeleton className="h-10 w-full" />
            </div>
          </main>
        ) : currentUser === null ? (
          <AuthScreen onLogin={handleLogin} />
        ) : (
          <AppShell
            currentUser={currentUser}
            apiOk
            headerSearch={{
              value: leadFilters.q ?? '',
              onChange: handleHeaderSearchChange,
              placeholder: 'Search leads by name, email, phone, or VIN...',
              label: 'Search leads',
            }}
            onLogout={handleLogout}
          >
            <LeadDashboard
              currentUser={currentUser}
              filters={leadFilters}
              onFiltersChange={setLeadFilters}
              selectedLeadId={leadDashboardState.leadId}
              onSelectedLeadChange={setLeadId}
            />
          </AppShell>
        )}
        <Toaster />
      </TooltipProvider>
    </QueryClientProvider>
  )
}
