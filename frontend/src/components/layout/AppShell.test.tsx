import { fireEvent, render, screen } from '@testing-library/react'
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

  it('shouldCallSearchChangeWhenHeaderSearchChanges', () => {
    const onSearchChange = vi.fn()

    render(
      <TooltipProvider>
        <AppShell
          currentUser={miaManager}
          apiOk
          headerSearch={{
            value: '',
            onChange: onSearchChange,
            label: 'Search leads',
          }}
          onLogout={vi.fn()}
        >
          <div>Dashboard</div>
        </AppShell>
      </TooltipProvider>,
    )

    fireEvent.change(screen.getByRole('textbox', { name: 'Search leads' }), {
      target: { value: 'Sam' },
    })

    expect(onSearchChange).toHaveBeenCalledWith('Sam')
  })

  it('shouldRenderHeaderSearchValueWhenSearchIsControlled', () => {
    render(
      <TooltipProvider>
        <AppShell
          currentUser={miaManager}
          apiOk
          headerSearch={{
            value: 'Sam',
            onChange: vi.fn(),
            label: 'Search leads',
          }}
          onLogout={vi.fn()}
        >
          <div>Dashboard</div>
        </AppShell>
      </TooltipProvider>,
    )

    expect(screen.getByRole('textbox', { name: 'Search leads' })).toHaveValue('Sam')
  })
})
