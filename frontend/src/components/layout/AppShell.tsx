import {
  InboxIcon,
  LogOutIcon,
  SearchIcon,
} from 'lucide-react'
import type { ReactNode } from 'react'
import { Avatar, AvatarFallback } from '@/components/ui/avatar'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip'
import { CreateStaffUserDialog } from '@/features/auth/CreateStaffUserDialog'
import type { CurrentUserResponse } from '@/features/leads/types'
import { NotificationDropdown } from './NotificationDropdown'

type AppShellProps = {
  currentUser: CurrentUserResponse
  apiOk: boolean
  onLogout: () => void
  headerSearch?: {
    value: string
    onChange: (value: string) => void
    placeholder?: string
    label?: string
  }
  children: ReactNode
}

export function AppShell({
  currentUser,
  apiOk,
  onLogout,
  headerSearch,
  children,
}: AppShellProps) {
  const displayName = currentUser.displayName
  const headerSearchLabel = headerSearch?.label ?? 'Search leads'
  const headerSearchPlaceholder =
    headerSearch?.placeholder ?? 'Search leads by name, email, phone, or VIN...'

  return (
    <div className="min-h-screen bg-background text-foreground">
      <aside className="fixed inset-y-0 left-0 hidden w-56 flex-col border-r border-white/10 bg-[#061d2f] text-white lg:flex">
        <div className="flex h-16 items-center px-5">
          <div className="text-lg font-semibold">
            Keyloop <span className="font-normal text-white/75">Leads</span>
          </div>
        </div>
        <nav className="flex flex-1 flex-col gap-1 px-3 py-4" aria-label="Primary">
          <div
            aria-current="page"
            className="flex h-10 items-center gap-3 rounded-md bg-white/12 px-3 text-left text-sm text-white shadow-sm ring-1 ring-white/10"
          >
            <InboxIcon className="size-4" />
            <span>Inbox</span>
          </div>
        </nav>
      </aside>

      <div className="min-h-screen lg:pl-56">
        <header className="sticky top-0 z-20 flex h-16 items-center justify-between border-b bg-background/95 px-4 backdrop-blur supports-[backdrop-filter]:bg-background/80 lg:px-6">
          <div className="flex min-w-0 items-center gap-3">
            <div className="flex h-9 min-w-0 items-center gap-2 rounded-lg border bg-card px-2.5 text-sm">
              <Avatar className="size-6">
                <AvatarFallback>{initials(displayName)}</AvatarFallback>
              </Avatar>
              <div className="hidden min-w-0 flex-col leading-tight sm:flex">
                <span className="truncate font-medium">{displayName}</span>
                <span className="truncate text-xs text-muted-foreground">{currentUser.role}</span>
              </div>
            </div>
            <div className="relative hidden w-[420px] max-w-[42vw] md:block">
              <SearchIcon className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
              <Input
                aria-label={headerSearchLabel}
                className="h-9 pl-9"
                disabled={!headerSearch}
                onChange={(event) => headerSearch?.onChange(event.target.value)}
                placeholder={headerSearchPlaceholder}
                value={headerSearch?.value ?? ''}
              />
            </div>
          </div>
          <div className="flex items-center gap-3">
            {currentUser.role === 'ADMIN' && <CreateStaffUserDialog />}
            <div className="hidden items-center gap-2 rounded-md border bg-card px-3 py-2 text-sm md:flex">
              <span
                className={`size-2 rounded-full ${apiOk ? 'bg-emerald-500' : 'bg-red-500'}`}
                aria-hidden="true"
              />
              <span className="font-medium">API: {apiOk ? 'OK' : 'Check'}</span>
              <span className="text-muted-foreground">Spring Boot</span>
            </div>
            <NotificationDropdown />
            <Tooltip>
              <TooltipTrigger render={<Button size="icon" variant="outline" aria-label="Sign out" onClick={onLogout} />}>
                <LogOutIcon />
              </TooltipTrigger>
              <TooltipContent>Sign out</TooltipContent>
            </Tooltip>
          </div>
        </header>
        <main className="px-4 py-5 lg:px-6">{children}</main>
      </div>
    </div>
  )
}

function initials(displayName: string) {
  return displayName
    .split(' ')
    .map((part) => part[0])
    .join('')
    .slice(0, 2)
    .toUpperCase()
}
