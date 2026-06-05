import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { leadDetail, referenceData } from '@/test/fixtures'
import { LeadDetailPanel } from './LeadDetailPanel'

describe('LeadDetailPanel', () => {
  it('shouldRenderAssignmentControlsWhenUserCanAssign', () => {
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    expect(screen.getByText('Assign To')).toBeInTheDocument()
    expect(screen.getByText('Alice Sales')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Update' })).not.toBeInTheDocument()
  })

  it('shouldShowValidationErrorWhenActivitySummaryIsBlank', async () => {
    const onLogActivity = vi.fn()
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={onLogActivity}
      />,
    )

    await userEvent.click(screen.getByRole('button', { name: 'Log Activity' }))

    expect(screen.getByRole('alert')).toHaveTextContent('Activity summary is required.')
    expect(onLogActivity).not.toHaveBeenCalled()
  })

  it('shouldSubmitStatusReasonWhenStatusSaveClicked', async () => {
    const onStatusChange = vi.fn()
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        onStatusChange={onStatusChange}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    await userEvent.click(screen.getByLabelText('Lead status'))
    await userEvent.click(await screen.findByRole('option', { name: 'Contacted' }))
    await userEvent.type(screen.getByLabelText('Status reason'), 'Customer replied by email')
    await userEvent.click(screen.getByRole('button', { name: 'Save Status' }))

    expect(onStatusChange).toHaveBeenCalledWith(
      '70000000-0000-0000-0000-000000000001',
      'CONTACTED',
      'Customer replied by email',
    )
  })

  it('shouldShowOnlyCurrentAndValidNextStatusesWhenStatusDropdownOpens', async () => {
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    await userEvent.click(screen.getByLabelText('Lead status'))

    expect(await screen.findByRole('option', { name: 'New' })).toBeInTheDocument()
    expect(screen.getByRole('option', { name: 'Contacted' })).toBeInTheDocument()
    expect(screen.getByRole('option', { name: 'Closed Lost' })).toBeInTheDocument()
    expect(screen.queryByRole('option', { name: 'Qualified' })).not.toBeInTheDocument()
    expect(screen.queryByRole('option', { name: 'Appointment Set' })).not.toBeInTheDocument()
    expect(screen.queryByRole('option', { name: 'Closed Won' })).not.toBeInTheDocument()
  })

  it('shouldShowOnlyCurrentStatusWhenLeadIsClosed', async () => {
    render(
      <LeadDetailPanel
        lead={{ ...leadDetail, status: 'CLOSED_WON' }}
        referenceData={referenceData}
        canAssign
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    await userEvent.click(screen.getByLabelText('Lead status'))

    expect(await screen.findByRole('option', { name: 'Closed Won' })).toBeInTheDocument()
    expect(screen.queryByRole('option', { name: 'Contacted' })).not.toBeInTheDocument()
    expect(screen.queryByRole('option', { name: 'Closed Lost' })).not.toBeInTheDocument()
  })

  it('shouldShowValidationErrorWhenStatusReasonIsTooLong', async () => {
    const onStatusChange = vi.fn()
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        onStatusChange={onStatusChange}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    await userEvent.click(screen.getByLabelText('Lead status'))
    await userEvent.click(await screen.findByRole('option', { name: 'Contacted' }))
    fireEvent.change(screen.getByLabelText('Status reason'), { target: { value: 'a'.repeat(2001) } })
    await userEvent.click(screen.getByRole('button', { name: 'Save Status' }))

    expect(screen.getByRole('alert')).toHaveTextContent('Status reason must be 2000 characters or fewer.')
    expect(onStatusChange).not.toHaveBeenCalled()
  })

  it('shouldRenderStatusChangeTimelineItemWhenActivityTypeIsStatusChange', () => {
    render(
      <LeadDetailPanel
        lead={{
          ...leadDetail,
          activities: [
            ...leadDetail.activities,
            {
              id: '90000000-0000-0000-0000-000000000099',
              actorUserId: referenceData.salesUsers[0].id,
              actorDisplayName: 'Alice Sales',
              type: 'STATUS_CHANGE',
              summary: 'Status changed from NEW to CONTACTED',
              notes: 'Customer replied by email',
              occurredAt: '2026-05-29T09:00:00Z',
              nextFollowUpAt: null,
              previousStatus: 'NEW',
              newStatus: 'CONTACTED',
              createdAt: '2026-05-29T09:00:01Z',
            },
          ],
        }}
        referenceData={referenceData}
        canAssign
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    expect(screen.getByText('Status changed from New to Contacted')).toBeInTheDocument()
    expect(screen.getByText('Customer replied by email')).toBeInTheDocument()
  })
})
