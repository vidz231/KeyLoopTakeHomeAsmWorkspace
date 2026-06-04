import { useState } from 'react'
import type { FormEvent } from 'react'
import { AlertCircleIcon, UserPlusIcon } from 'lucide-react'
import { toast } from 'sonner'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import {
  Select,
  SelectContent,
  SelectGroup,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { createStaffUser } from '@/services/auth-service'
import type { CreateStaffUserRequest } from '@/features/leads/types'

const initialRequest: CreateStaffUserRequest = {
  email: '',
  displayName: '',
  role: 'SALES',
  password: '',
  passwordConfirmation: '',
}

export function CreateStaffUserDialog() {
  const [open, setOpen] = useState(false)
  const [request, setRequest] = useState<CreateStaffUserRequest>(initialRequest)
  const [error, setError] = useState<string>()
  const [isSubmitting, setIsSubmitting] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(undefined)
    setIsSubmitting(true)
    try {
      const response = await createStaffUser(request)
      toast.success(`${response.displayName} created`)
      setRequest(initialRequest)
      setOpen(false)
    } catch (nextError) {
      setError(nextError instanceof Error ? nextError.message : 'Account creation failed')
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger render={<Button variant="outline" />}>
        <UserPlusIcon data-icon="inline-start" />
        Create account
      </DialogTrigger>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Create account</DialogTitle>
          <DialogDescription>Add a dealership staff user.</DialogDescription>
        </DialogHeader>
        <form className="grid gap-4" onSubmit={submit}>
          {error && (
            <Alert variant="destructive">
              <AlertCircleIcon />
              <AlertTitle>Account not created</AlertTitle>
              <AlertDescription>{error}</AlertDescription>
            </Alert>
          )}

          <div className="grid gap-2">
            <Label htmlFor="staff-email">Email</Label>
            <Input
              id="staff-email"
              type="email"
              autoComplete="off"
              value={request.email}
              onChange={(event) => setRequest((current) => ({ ...current, email: event.target.value }))}
              required
            />
          </div>

          <div className="grid gap-2">
            <Label htmlFor="staff-display-name">Display name</Label>
            <Input
              id="staff-display-name"
              value={request.displayName}
              onChange={(event) => setRequest((current) => ({ ...current, displayName: event.target.value }))}
              required
            />
          </div>

          <div className="grid gap-2">
            <Label>Role</Label>
            <Select
              value={request.role}
              onValueChange={(role) =>
                setRequest((current) => ({ ...current, role: role as CreateStaffUserRequest['role'] }))
              }
            >
              <SelectTrigger className="w-full" aria-label="Role">
                <SelectValue>{request.role === 'SALES' ? 'Sales' : 'Manager'}</SelectValue>
              </SelectTrigger>
              <SelectContent>
                <SelectGroup>
                  <SelectItem value="SALES">Sales</SelectItem>
                  <SelectItem value="MANAGER">Manager</SelectItem>
                </SelectGroup>
              </SelectContent>
            </Select>
          </div>

          <div className="grid gap-2">
            <Label htmlFor="staff-password">Password</Label>
            <Input
              id="staff-password"
              type="password"
              autoComplete="new-password"
              value={request.password}
              onChange={(event) => setRequest((current) => ({ ...current, password: event.target.value }))}
              required
            />
          </div>

          <div className="grid gap-2">
            <Label htmlFor="staff-password-confirmation">Confirm password</Label>
            <Input
              id="staff-password-confirmation"
              type="password"
              autoComplete="new-password"
              value={request.passwordConfirmation}
              onChange={(event) =>
                setRequest((current) => ({ ...current, passwordConfirmation: event.target.value }))
              }
              required
            />
          </div>

          <DialogFooter className="mt-1">
            <Button type="submit" disabled={isSubmitting}>
              <UserPlusIcon data-icon="inline-start" />
              {isSubmitting ? 'Creating' : 'Create account'}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  )
}
