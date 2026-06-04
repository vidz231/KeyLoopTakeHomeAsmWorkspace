import { render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { TooltipProvider } from '@/components/ui/tooltip'
import { AppShell } from './AppShell'
import { miaManager } from '@/test/fixtures'
import type { CurrentUserResponse } from '@/features/leads/types'

describe('AppShell', () => {
  it('shouldShowCreateAccountWhenCurrentUserIsAdmin', () => {
    render(
      <TooltipProvider>
        <AppShell currentUser={{ ...miaManager, role: 'ADMIN' }} apiOk onLogout={vi.fn()}>
          <div>Dashboard</div>
        </AppShell>
      </TooltipProvider>,
    )

    expect(screen.getByRole('button', { name: 'Create account' })).toBeInTheDocument()
  })

  it('shouldHideCreateAccountWhenCurrentUserIsNotAdmin', () => {
    const salesUser: CurrentUserResponse = { ...miaManager, role: 'SALES' }

    render(
      <TooltipProvider>
        <AppShell currentUser={salesUser} apiOk onLogout={vi.fn()}>
          <div>Dashboard</div>
        </AppShell>
      </TooltipProvider>,
    )

    expect(screen.queryByRole('button', { name: 'Create account' })).not.toBeInTheDocument()
  })
})
