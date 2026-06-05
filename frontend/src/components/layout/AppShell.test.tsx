import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import { afterAll, afterEach, beforeAll, describe, expect, it, vi } from 'vitest'
import { TooltipProvider } from '@/components/ui/tooltip'
import { AppShell } from './AppShell'
import { envelope, miaManager, notificationsPage, statusNotification } from '@/test/fixtures'
import type { CurrentUserResponse, NotificationListResponse } from '@/features/leads/types'

type HeaderSearchProps = {
  value: string
  onChange: (value: string) => void
  placeholder?: string
  label?: string
}

let currentNotifications: NotificationListResponse = notificationsPage

const server = setupServer(
  http.get('*/api/v1/auth/csrf', () => HttpResponse.json(envelope({
    headerName: 'X-CSRF-TOKEN',
    token: 'csrf-token',
  }))),
  http.get('*/api/v1/notifications', () => HttpResponse.json(envelope(currentNotifications))),
  http.patch('*/api/v1/notifications/:notificationId/read', () => {
    const readNotification = {
      ...statusNotification,
      readAt: '2026-06-05T09:10:00Z',
      expiresAt: '2026-07-05T09:10:00Z',
    }
    currentNotifications = {
      ...notificationsPage,
      items: [readNotification],
      unreadCount: 0,
    }
    return HttpResponse.json(envelope(readNotification))
  }),
  http.patch('*/api/v1/notifications/read-all', () => {
    currentNotifications = {
      ...notificationsPage,
      items: [
        {
          ...statusNotification,
          readAt: '2026-06-05T09:10:00Z',
          expiresAt: '2026-07-05T09:10:00Z',
        },
      ],
      unreadCount: 0,
    }
    return HttpResponse.json(envelope({ markedRead: 1, unreadCount: 0 }))
  }),
)

describe('AppShell', () => {
  beforeAll(() => server.listen())
  afterEach(() => {
    currentNotifications = notificationsPage
    server.resetHandlers()
  })
  afterAll(() => server.close())

  it('shouldShowCreateAccountWhenCurrentUserIsAdmin', () => {
    renderShell({ ...miaManager, role: 'ADMIN' })

    expect(screen.getByRole('button', { name: 'Create account' })).toBeInTheDocument()
  })

  it('shouldHideCreateAccountWhenCurrentUserIsNotAdmin', () => {
    const salesUser: CurrentUserResponse = { ...miaManager, role: 'SALES' }

    renderShell(salesUser)

    expect(screen.queryByRole('button', { name: 'Create account' })).not.toBeInTheDocument()
  })

  it('shouldRenderUnreadNotificationBadgeWhenNotificationsLoad', async () => {
    renderShell(miaManager)

    expect(await screen.findByRole('button', { name: 'Notifications, 1 unread' })).toBeInTheDocument()
  })

  it('shouldMarkNotificationReadWhenNotificationActionClicked', async () => {
    renderShell(miaManager)

    await userEvent.click(await screen.findByRole('button', { name: 'Notifications, 1 unread' }))
    expect(await screen.findByText('Sam Taylor')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Mark Sam Taylor notification read' }))

    expect(await screen.findByText('0 unread')).toBeInTheDocument()
  })

  it('shouldMarkAllNotificationsReadWhenBulkActionClicked', async () => {
    renderShell(miaManager)

    await userEvent.click(await screen.findByRole('button', { name: 'Notifications, 1 unread' }))
    await userEvent.click(await screen.findByRole('button', { name: 'Mark all' }))

    expect(await screen.findByText('0 unread')).toBeInTheDocument()
  })

  it('shouldCallSearchChangeWhenHeaderSearchChanges', () => {
    const onSearchChange = vi.fn()

    renderShell(miaManager, {
      value: '',
      onChange: onSearchChange,
      label: 'Search leads',
    })

    fireEvent.change(screen.getByRole('textbox', { name: 'Search leads' }), {
      target: { value: 'Sam' },
    })

    expect(onSearchChange).toHaveBeenCalledWith('Sam')
  })

  it('shouldRenderHeaderSearchValueWhenSearchIsControlled', () => {
    renderShell(miaManager, {
      value: 'Sam',
      onChange: vi.fn(),
      label: 'Search leads',
    })

    expect(screen.getByRole('textbox', { name: 'Search leads' })).toHaveValue('Sam')
  })
})

function renderShell(currentUser: CurrentUserResponse, headerSearch?: HeaderSearchProps) {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  render(
    <QueryClientProvider client={queryClient}>
      <TooltipProvider>
        <AppShell currentUser={currentUser} apiOk headerSearch={headerSearch} onLogout={vi.fn()}>
          <div>Dashboard</div>
        </AppShell>
      </TooltipProvider>
    </QueryClientProvider>,
  )
}
