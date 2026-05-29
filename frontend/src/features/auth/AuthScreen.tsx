import { useState } from 'react'
import type { FormEvent } from 'react'
import { AlertCircleIcon, LockIcon, LogInIcon, MailIcon, ShieldCheckIcon, UserIcon } from 'lucide-react'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import type { LoginRequest } from '@/features/leads/types'

type AuthScreenProps = {
  onLogin: (request: LoginRequest) => Promise<void>
}

export function AuthScreen({ onLogin }: AuthScreenProps) {
  const [email, setEmail] = useState('mia.manager@example.com')
  const [password, setPassword] = useState('KeyloopDemo!2026')
  const [error, setError] = useState<string>()
  const [isSubmitting, setIsSubmitting] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(undefined)
    setIsSubmitting(true)
    try {
      await onLogin({ email, password })
    } catch (nextError) {
      setError(nextError instanceof Error ? nextError.message : 'Sign in failed')
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <main className="min-h-screen bg-background text-foreground">
      <aside className="fixed inset-y-0 left-0 hidden w-56 flex-col bg-[#061d2f] px-6 py-7 text-white lg:flex">
        <div className="flex items-center gap-3">
          <div className="text-3xl font-semibold leading-none text-[#33c7bd]">K</div>
          <div className="text-base font-semibold">Keyloop Leads</div>
        </div>
      </aside>

      <section className="grid min-h-screen place-items-center px-4 py-8 lg:pl-56">
        <div className="grid w-full max-w-5xl overflow-hidden rounded-lg border bg-card shadow-sm lg:grid-cols-2">
          <section className="flex min-h-[560px] flex-col justify-between p-6 sm:p-8 lg:p-12">
            <div className="flex items-center gap-4 text-[#061d2f]">
              <div className="text-4xl font-semibold leading-none text-[#33c7bd]">K</div>
              <div className="text-2xl font-semibold">
                Keyloop <span className="font-normal text-muted-foreground">Leads</span>
              </div>
            </div>

            <form className="mx-auto flex w-full max-w-sm flex-col gap-5" onSubmit={submit}>
              <div className="flex flex-col gap-2">
                <h1 className="text-2xl font-semibold tracking-normal">Sign in</h1>
                <p className="text-sm text-muted-foreground">Dealership staff access</p>
              </div>

              {error && (
                <Alert variant="destructive">
                  <AlertCircleIcon />
                  <AlertTitle>Sign in failed</AlertTitle>
                  <AlertDescription>{error}</AlertDescription>
                </Alert>
              )}

              <div className="flex flex-col gap-2">
                <Label htmlFor="email">Email</Label>
                <div className="relative">
                  <MailIcon className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
                  <Input
                    id="email"
                    className="h-10 pl-9"
                    type="email"
                    autoComplete="email"
                    value={email}
                    onChange={(event) => setEmail(event.target.value)}
                    required
                  />
                </div>
              </div>

              <div className="flex flex-col gap-2">
                <Label htmlFor="password">Password</Label>
                <div className="relative">
                  <LockIcon className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
                  <Input
                    id="password"
                    className="h-10 pl-9"
                    type="password"
                    autoComplete="current-password"
                    value={password}
                    onChange={(event) => setPassword(event.target.value)}
                    required
                  />
                </div>
              </div>

              <Button className="h-10 w-full" type="submit" disabled={isSubmitting}>
                <LogInIcon data-icon="inline-start" />
                {isSubmitting ? 'Signing in' : 'Sign in'}
              </Button>
            </form>

            <p className="text-xs text-muted-foreground">
              Demo password: <span className="font-medium text-foreground">KeyloopDemo!2026</span>
            </p>
          </section>

          <aside className="flex min-h-[560px] flex-col justify-between border-t p-6 sm:p-8 lg:border-l lg:border-t-0 lg:p-12">
            <div className="flex flex-col gap-6">
              <div className="flex flex-col gap-2">
                <h2 className="text-2xl font-semibold tracking-normal">Create account</h2>
                <p className="text-sm text-muted-foreground">Admins add Sales and Manager accounts after sign in.</p>
              </div>

              <div className="grid gap-5">
                <div className="grid gap-2">
                  <span className="text-sm font-medium">Display name</span>
                  <div className="flex h-10 items-center gap-3 rounded-lg border px-3 text-sm text-muted-foreground">
                    <UserIcon className="size-4" />
                    Created by admin
                  </div>
                </div>
                <div className="grid gap-2">
                  <span className="text-sm font-medium">Email</span>
                  <div className="flex h-10 items-center gap-3 rounded-lg border px-3 text-sm text-muted-foreground">
                    <MailIcon className="size-4" />
                    staff@dealership.com
                  </div>
                </div>
                <div className="grid gap-2">
                  <span className="text-sm font-medium">Role</span>
                  <div className="flex h-10 items-center gap-3 rounded-lg border px-3 text-sm text-muted-foreground">
                    <ShieldCheckIcon className="size-4" />
                    Sales or Manager
                  </div>
                </div>
              </div>
            </div>
            <div className="rounded-lg border bg-muted/40 p-4 text-sm text-muted-foreground">
              Website integration users remain API-only and cannot sign in here.
            </div>
          </aside>
        </div>
      </section>
    </main>
  )
}
