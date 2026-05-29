import {
  BellIcon,
  CalendarDaysIcon,
  CirclePlusIcon,
  InboxIcon,
  LayoutDashboardIcon,
  MenuIcon,
  SearchIcon,
  SettingsIcon,
} from 'lucide-react'
import type { ReactNode } from 'react'
import { Avatar, AvatarFallback } from '@/components/ui/avatar'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import {
  Select,
  SelectContent,
  SelectGroup,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { Separator } from '@/components/ui/separator'
import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip'
import type { CurrentUserResponse, Persona } from '@/features/leads/types'

type AppShellProps = {
  personas: Persona[]
  personaId: string
  onPersonaChange: (personaId: string) => void
  currentUser?: CurrentUserResponse
  apiOk: boolean
  children: ReactNode
}

const navItems = [
  { label: 'Inbox', icon: InboxIcon, active: true },
  { label: 'Pipeline', icon: LayoutDashboardIcon, active: false },
  { label: 'Follow-ups', icon: CalendarDaysIcon, active: false },
  { label: 'Create Lead', icon: CirclePlusIcon, active: false },
  { label: 'Settings', icon: SettingsIcon, active: false },
]

export function AppShell({
  personas,
  personaId,
  onPersonaChange,
  currentUser,
  apiOk,
  children,
}: AppShellProps) {
  const selectedPersona = personas.find((persona) => persona.id === personaId)
  const displayName = currentUser?.displayName ?? selectedPersona?.displayName ?? 'User'

  return (
    <div className="min-h-screen bg-background text-foreground">
      <aside className="fixed inset-y-0 left-0 hidden w-56 flex-col border-r border-white/10 bg-[#061d2f] text-white lg:flex">
        <div className="flex h-16 items-center px-5">
          <div className="text-lg font-semibold">
            Keyloop <span className="font-normal text-white/75">Leads</span>
          </div>
        </div>
        <nav className="flex flex-1 flex-col gap-1 px-3 py-4">
          {navItems.map((item) => (
            <button
              key={item.label}
              className={`flex h-10 items-center gap-3 rounded-md px-3 text-left text-sm transition ${
                item.active
                  ? 'bg-white/12 text-white shadow-sm ring-1 ring-white/10'
                  : 'text-white/72 hover:bg-white/8 hover:text-white'
              }`}
              type="button"
            >
              <item.icon className="size-4" />
              <span>{item.label}</span>
            </button>
          ))}
        </nav>
        <div className="px-3 py-4">
          <Separator className="mb-4 bg-white/10" />
          <Button className="w-full justify-start text-white hover:bg-white/8" variant="ghost">
            <MenuIcon data-icon="inline-start" />
            Collapse
          </Button>
        </div>
      </aside>

      <div className="min-h-screen lg:pl-56">
        <header className="sticky top-0 z-20 flex h-16 items-center justify-between border-b bg-background/95 px-4 backdrop-blur supports-[backdrop-filter]:bg-background/80 lg:px-6">
          <div className="flex min-w-0 items-center gap-3">
            <Button className="lg:hidden" size="icon" variant="ghost" aria-label="Open menu">
              <MenuIcon />
            </Button>
            <Select value={personaId} onValueChange={(next) => onPersonaChange(String(next))}>
              <SelectTrigger className="h-9 w-[210px] justify-between bg-card">
                <div className="flex min-w-0 items-center gap-2">
                  <Avatar className="size-6">
                    <AvatarFallback>{initials(displayName)}</AvatarFallback>
                  </Avatar>
                  <SelectValue>{displayName}</SelectValue>
                </div>
              </SelectTrigger>
              <SelectContent>
                <SelectGroup>
                  {personas.map((persona) => (
                    <SelectItem key={persona.id} value={persona.id}>
                      {persona.displayName}
                    </SelectItem>
                  ))}
                </SelectGroup>
              </SelectContent>
            </Select>
            <div className="relative hidden w-[420px] max-w-[42vw] md:block">
              <SearchIcon className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
              <Input className="h-9 pl-9" placeholder="Search leads by name, email, phone, or VIN..." />
            </div>
          </div>
          <div className="flex items-center gap-3">
            <div className="hidden items-center gap-2 rounded-md border bg-card px-3 py-2 text-sm md:flex">
              <span
                className={`size-2 rounded-full ${apiOk ? 'bg-emerald-500' : 'bg-red-500'}`}
                aria-hidden="true"
              />
              <span className="font-medium">API: {apiOk ? 'OK' : 'Check'}</span>
              <span className="text-muted-foreground">Spring Boot</span>
            </div>
            <Tooltip>
              <TooltipTrigger render={<Button size="icon" variant="outline" aria-label="Notifications" />}>
                <BellIcon />
              </TooltipTrigger>
              <TooltipContent>Notifications</TooltipContent>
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
