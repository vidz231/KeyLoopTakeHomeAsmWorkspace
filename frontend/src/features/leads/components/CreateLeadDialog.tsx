import { useState } from 'react'
import { PlusIcon } from 'lucide-react'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import type { CreateLeadRequest, LeadPriority, ReferenceDataResponse } from '@/features/leads/types'
import { OptionSelect } from './OptionSelect'

type CreateLeadDialogProps = {
  referenceData?: ReferenceDataResponse
  isBusy?: boolean
  onCreateLead: (request: CreateLeadRequest) => void
}

type FormState = {
  firstName: string
  lastName: string
  email: string
  phone: string
  vin: string
  make: string
  model: string
  modelYear: string
  registrationNumber: string
  sourceCode?: string
  campaignId?: string
  priority?: LeadPriority
  inquiryMessage: string
}

const initialState: FormState = {
  firstName: '',
  lastName: '',
  email: '',
  phone: '',
  vin: '',
  make: '',
  model: '',
  modelYear: '',
  registrationNumber: '',
  inquiryMessage: '',
}

export function CreateLeadDialog({ referenceData, isBusy, onCreateLead }: CreateLeadDialogProps) {
  const [open, setOpen] = useState(false)
  const [form, setForm] = useState<FormState>(initialState)

  const update = (patch: Partial<FormState>) => setForm((current) => ({ ...current, ...patch }))
  const canSubmit = form.firstName && form.lastName && form.make && form.model && form.sourceCode

  const submit = () => {
    if (!canSubmit || !form.sourceCode) {
      return
    }
    onCreateLead({
      customer: {
        firstName: form.firstName,
        lastName: form.lastName,
        email: form.email || undefined,
        phone: form.phone || undefined,
      },
      vehicle: {
        vin: form.vin || undefined,
        make: form.make,
        model: form.model,
        modelYear: form.modelYear ? Number(form.modelYear) : undefined,
        registrationNumber: form.registrationNumber || undefined,
      },
      sourceCode: form.sourceCode,
      campaignId: form.campaignId,
      priority: form.priority,
      inquiryMessage: form.inquiryMessage || undefined,
      receivedAt: new Date().toISOString(),
    })
    setForm(initialState)
    setOpen(false)
  }

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger render={<Button />}>
        <PlusIcon data-icon="inline-start" />
        Create Lead
      </DialogTrigger>
      <DialogContent className="sm:max-w-2xl">
        <DialogHeader>
          <DialogTitle>Create website lead</DialogTitle>
        </DialogHeader>
        <div className="grid gap-4 md:grid-cols-2">
          <Field label="First name" value={form.firstName} onChange={(firstName) => update({ firstName })} />
          <Field label="Last name" value={form.lastName} onChange={(lastName) => update({ lastName })} />
          <Field label="Email" value={form.email} onChange={(email) => update({ email })} />
          <Field label="Phone" value={form.phone} onChange={(phone) => update({ phone })} />
          <Field label="VIN" value={form.vin} onChange={(vin) => update({ vin })} />
          <Field label="Make" value={form.make} onChange={(make) => update({ make })} />
          <Field label="Model" value={form.model} onChange={(model) => update({ model })} />
          <Field label="Model year" value={form.modelYear} onChange={(modelYear) => update({ modelYear })} />
          <Field
            label="Registration"
            value={form.registrationNumber}
            onChange={(registrationNumber) => update({ registrationNumber })}
          />
          <OptionSelect
            label="Source"
            allLabel="Choose source"
            value={form.sourceCode}
            options={(referenceData?.sources ?? []).map((source) => ({
              value: source.code,
              label: source.name,
            }))}
            onChange={(sourceCode) => update({ sourceCode })}
          />
          <OptionSelect
            label="Campaign"
            value={form.campaignId}
            options={(referenceData?.campaigns ?? []).map((campaign) => ({
              value: campaign.id,
              label: campaign.name,
            }))}
            onChange={(campaignId) => update({ campaignId })}
          />
          <OptionSelect
            label="Priority"
            value={form.priority}
            options={(referenceData?.priorities ?? []).map((priority) => ({
              value: priority.value,
              label: priority.label,
            }))}
            onChange={(priority) => update({ priority: priority as LeadPriority | undefined })}
          />
          <label className="flex flex-col gap-2 md:col-span-2">
            <Label>Inquiry message</Label>
            <Textarea
              value={form.inquiryMessage}
              onChange={(event) => update({ inquiryMessage: event.target.value })}
              placeholder="Customer inquiry"
            />
          </label>
        </div>
        <DialogFooter>
          <Button disabled={!canSubmit || isBusy} onClick={submit}>
            Create Lead
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}

function Field({
  label,
  value,
  onChange,
}: {
  label: string
  value: string
  onChange: (value: string) => void
}) {
  return (
    <label className="flex flex-col gap-2">
      <Label>{label}</Label>
      <Input value={value} onChange={(event) => onChange(event.target.value)} />
    </label>
  )
}
