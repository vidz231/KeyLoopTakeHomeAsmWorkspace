import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { leadDetail, referenceData } from '@/test/fixtures'
import type { LeadDetailResponse } from '@/features/leads/types'
import { LeadDetailPanel } from './LeadDetailPanel'

describe('LeadDetailPanel', () => {
  it('shouldRenderAssignmentControlsWhenUserCanAssign', () => {
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    expect(screen.getByText('Assign To')).toBeInTheDocument()
    expect(screen.getByText('Alice Sales')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Change Status' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Log Activity' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Update' })).not.toBeInTheDocument()
    expect(screen.queryByRole('textbox', { name: 'Summary' })).not.toBeInTheDocument()
  })

  it('shouldRenderStatusEditorWhenUserCanUpdateStatus', () => {
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign={false}
        canUpdateStatus
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    expect(screen.getByRole('button', { name: 'Change Status' })).toBeInTheDocument()
  })

  it('shouldKeepActivityTimelineScrollableWhenManyActivitiesExist', () => {
    render(
      <LeadDetailPanel
        lead={leadWithManyActivities()}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    const timeline = screen.getByTestId('activity-timeline-scroll')
    expect(timeline).toHaveClass('h-72', 'overflow-y-auto')
    expect(timeline).toHaveAccessibleName('Activity Timeline entries')
    expect(within(timeline).getByText('Timeline activity 01')).toBeInTheDocument()
    expect(within(timeline).getByText('Timeline activity 12')).toBeInTheDocument()
  })

  it('shouldOpenLogActivityDialogWhenLogActivityActionClicked', async () => {
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    expect(screen.queryByRole('dialog', { name: 'Log activity' })).not.toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Log Activity' }))

    const dialog = await screen.findByRole('dialog', { name: 'Log activity' })
    expect(within(dialog).getByRole('textbox', { name: 'Summary' })).toBeInTheDocument()
    expect(within(dialog).getByRole('textbox', { name: 'Notes' })).toBeInTheDocument()
  })

  it('shouldShowValidationErrorWhenActivityDialogSummaryIsBlank', async () => {
    const onLogActivity = vi.fn()
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={onLogActivity}
      />,
    )

    await userEvent.click(screen.getByRole('button', { name: 'Log Activity' }))
    const dialog = await screen.findByRole('dialog', { name: 'Log activity' })
    await userEvent.click(within(dialog).getByRole('button', { name: 'Save Activity' }))

    expect(screen.getByRole('alert')).toHaveTextContent('Activity summary is required.')
    expect(onLogActivity).not.toHaveBeenCalled()
  })

  it('shouldSubmitActivityWhenDialogFormIsValid', async () => {
    const onLogActivity = vi.fn()
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={onLogActivity}
      />,
    )

    await userEvent.click(screen.getByRole('button', { name: 'Log Activity' }))
    const dialog = await screen.findByRole('dialog', { name: 'Log activity' })
    await userEvent.type(
      within(dialog).getByRole('textbox', { name: 'Summary' }),
      'Called customer from panel',
    )
    await userEvent.type(
      within(dialog).getByRole('textbox', { name: 'Notes' }),
      'Customer wants a Saturday appointment',
    )
    await userEvent.click(within(dialog).getByRole('button', { name: 'Save Activity' }))

    expect(onLogActivity).toHaveBeenCalledWith(
      leadDetail.id,
      expect.objectContaining({
        type: 'NOTE',
        summary: 'Called customer from panel',
        notes: 'Customer wants a Saturday appointment',
        occurredAt: expect.any(String),
      }),
    )
    await waitFor(() =>
      expect(screen.queryByRole('dialog', { name: 'Log activity' })).not.toBeInTheDocument(),
    )
  })

  it('shouldSendNextFollowUpAtWhenActivitySchedulesFollowUp', async () => {
    const onLogActivity = vi.fn()
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={onLogActivity}
      />,
    )

    await userEvent.click(screen.getByRole('button', { name: 'Log Activity' }))
    const dialog = await screen.findByRole('dialog', { name: 'Log activity' })
    await userEvent.type(within(dialog).getByRole('textbox', { name: 'Summary' }), 'Scheduled next call')
    fireEvent.change(within(dialog).getByLabelText('Next follow-up'), {
      target: { value: '2026-05-31T09:30' },
    })
    await userEvent.click(within(dialog).getByRole('button', { name: 'Save Activity' }))

    expect(onLogActivity).toHaveBeenCalledWith(
      leadDetail.id,
      expect.objectContaining({
        summary: 'Scheduled next call',
        nextFollowUpAt: new Date('2026-05-31T09:30').toISOString(),
      }),
    )
  })

  it('shouldSendCompletedFollowUpIdWhenCompletingFollowUp', async () => {
    const onLogActivity = vi.fn()
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={onLogActivity}
      />,
    )

    await userEvent.click(screen.getByRole('button', { name: 'Log Activity' }))
    const dialog = await screen.findByRole('dialog', { name: 'Log activity' })
    await userEvent.click(within(dialog).getByLabelText('Complete follow-up'))
    await userEvent.click(await screen.findByRole('option', { name: /30 May/ }))
    await userEvent.type(within(dialog).getByLabelText('Summary'), 'Completed follow-up call')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Save Activity' }))

    expect(onLogActivity).toHaveBeenCalledWith(
      leadDetail.id,
      expect.objectContaining({
        summary: 'Completed follow-up call',
        completedFollowUpId: leadDetail.followUps[0].id,
      }),
    )
  })

  it('shouldOpenStatusDialogWhenChangeStatusActionClicked', async () => {
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    expect(screen.queryByLabelText('Lead status')).not.toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Change Status' }))

    const dialog = await screen.findByRole('dialog', { name: 'Change lead status' })
    expect(within(dialog).getByLabelText('Lead status')).toBeInTheDocument()
    expect(within(dialog).getByRole('textbox', { name: 'Status reason' })).toBeInTheDocument()
  })

  it('shouldCallStatusChangeWhenManagerChangesStatus', async () => {
    const onStatusChange = vi.fn()
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        onStatusChange={onStatusChange}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    await userEvent.click(screen.getByRole('button', { name: 'Change Status' }))
    const dialog = await screen.findByRole('dialog', { name: 'Change lead status' })
    await userEvent.click(within(dialog).getByLabelText('Lead status'))
    await userEvent.click(await screen.findByRole('option', { name: 'Contacted' }))
    await userEvent.type(within(dialog).getByLabelText('Status reason'), 'Customer replied by email')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Save Status' }))

    expect(onStatusChange).toHaveBeenCalledWith(
      '70000000-0000-0000-0000-000000000001',
      'CONTACTED',
      'Customer replied by email',
    )
    expect(screen.queryByRole('dialog', { name: 'Confirm status change' })).not.toBeInTheDocument()
  })

  it('shouldRequireConfirmationWhenNextStatusIsClosedWon', async () => {
    const onStatusChange = vi.fn()
    render(
      <LeadDetailPanel
        lead={{ ...leadDetail, status: 'APPOINTMENT_SET' }}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        onStatusChange={onStatusChange}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    await userEvent.click(screen.getByRole('button', { name: 'Change Status' }))
    const statusDialog = await screen.findByRole('dialog', { name: 'Change lead status' })
    await userEvent.click(within(statusDialog).getByLabelText('Lead status'))
    await userEvent.click(await screen.findByRole('option', { name: 'Closed Won' }))
    await userEvent.click(within(statusDialog).getByRole('button', { name: 'Save Status' }))

    const confirmDialog = await screen.findByRole('dialog', { name: 'Confirm status change' })
    expect(within(confirmDialog).getByText(/Sam Taylor will be marked as Closed Won/)).toBeInTheDocument()
    expect(onStatusChange).not.toHaveBeenCalled()

    await userEvent.click(within(confirmDialog).getByRole('button', { name: 'Confirm Status Change' }))

    expect(onStatusChange).toHaveBeenCalledWith(
      '70000000-0000-0000-0000-000000000001',
      'CLOSED_WON',
      undefined,
    )
  })

  it('shouldHideStatusEditorWhenUserCannotUpdateStatus', () => {
    const onStatusChange = vi.fn()
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign={false}
        canUpdateStatus={false}
        onStatusChange={onStatusChange}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    expect(screen.queryByRole('button', { name: 'Change Status' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Request Close' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Update' })).not.toBeInTheDocument()
    expect(screen.queryByRole('dialog', { name: 'Change lead status' })).not.toBeInTheDocument()
    expect(onStatusChange).not.toHaveBeenCalled()
  })

  it('shouldKeepReadOnlyStatusBadgeWhenUserCannotUpdateStatus', () => {
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign={false}
        canUpdateStatus={false}
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    expect(screen.getAllByText('New').length).toBeGreaterThan(0)
    expect(screen.getByRole('region', { name: 'Lead actions' })).toHaveTextContent('Current status')
  })

  it('shouldKeepAssignmentControlsWhenStatusEditorIsHidden', () => {
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        canUpdateStatus={false}
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    expect(screen.queryByRole('button', { name: 'Change Status' })).not.toBeInTheDocument()
    expect(screen.getByText('Assign To')).toBeInTheDocument()
    expect(screen.getByText('Alice Sales')).toBeInTheDocument()
    expect(screen.getByLabelText('Assign to')).toBeEnabled()
  })

  it('shouldRenderRequestCloseForSalesperson', () => {
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign={false}
        canUpdateStatus={false}
        canRequestClosure
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    expect(screen.getByRole('button', { name: 'Request Close' })).toBeInTheDocument()
  })

  it('shouldNotRenderManualStatusChangeForSalesperson', () => {
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign={false}
        canUpdateStatus={false}
        canRequestClosure
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    expect(screen.queryByRole('button', { name: 'Change Status' })).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Request Close' })).toBeInTheDocument()
  })

  it('shouldSubmitClosureRequestWhenSalespersonRequestsClose', async () => {
    const onRequestClosure = vi.fn()
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign={false}
        canUpdateStatus={false}
        canRequestClosure
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
        onRequestClosure={onRequestClosure}
      />,
    )

    await userEvent.click(screen.getByRole('button', { name: 'Request Close' }))
    const dialog = await screen.findByRole('dialog', { name: 'Request lead closure' })
    await userEvent.click(within(dialog).getByLabelText('Requested status'))
    await userEvent.click(await screen.findByRole('option', { name: 'Closed Lost' }))
    await userEvent.type(within(dialog).getByLabelText('Closure reason'), 'Customer bought elsewhere')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Submit Request' }))

    expect(onRequestClosure).toHaveBeenCalledWith(
      leadDetail.id,
      {
        requestedStatus: 'CLOSED_LOST',
        reason: 'Customer bought elsewhere',
      },
    )
  })

  it('shouldRenderPendingClosureCardForManager', () => {
    render(
      <LeadDetailPanel
        lead={leadWithPendingClosureRequest()}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        canReviewClosure
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    expect(screen.getByText('Pending Closure Request')).toBeInTheDocument()
    expect(screen.getByText('Customer bought elsewhere')).toBeInTheDocument()
    expect(screen.getAllByText(/Alice Sales/).length).toBeGreaterThan(0)
    expect(screen.getByRole('button', { name: 'Approve' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Reject' })).toBeInTheDocument()
  })

  it('shouldCallApproveClosureRequestWhenManagerApproves', async () => {
    const onReviewClosure = vi.fn()
    const lead = leadWithPendingClosureRequest()
    render(
      <LeadDetailPanel
        lead={lead}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        canReviewClosure
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
        onReviewClosure={onReviewClosure}
      />,
    )

    await userEvent.type(screen.getByLabelText('Reviewer note'), 'Signed order verified')
    await userEvent.click(screen.getByRole('button', { name: 'Approve' }))

    expect(onReviewClosure).toHaveBeenCalledWith(
      lead.id,
      lead.pendingClosureRequest?.id,
      {
        decision: 'APPROVE',
        reviewerNote: 'Signed order verified',
      },
    )
  })

  it('shouldCallRejectClosureRequestWhenManagerRejects', async () => {
    const onReviewClosure = vi.fn()
    const lead = leadWithPendingClosureRequest()
    render(
      <LeadDetailPanel
        lead={lead}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        canReviewClosure
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
        onReviewClosure={onReviewClosure}
      />,
    )

    await userEvent.type(screen.getByLabelText('Reviewer note'), 'Try one more call')
    await userEvent.click(screen.getByRole('button', { name: 'Reject' }))

    expect(onReviewClosure).toHaveBeenCalledWith(
      lead.id,
      lead.pendingClosureRequest?.id,
      {
        decision: 'REJECT',
        reviewerNote: 'Try one more call',
      },
    )
  })

  it('shouldShowAllStatusesWhenManagerCanUpdateStatus', async () => {
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    await userEvent.click(screen.getByRole('button', { name: 'Change Status' }))
    await userEvent.click(
      within(await screen.findByRole('dialog', { name: 'Change lead status' })).getByLabelText('Lead status'),
    )

    expect(await screen.findByRole('option', { name: 'New' })).toBeInTheDocument()
    expect(screen.getByRole('option', { name: 'Contacted' })).toBeInTheDocument()
    expect(screen.getByRole('option', { name: 'Qualified' })).toBeInTheDocument()
    expect(screen.getByRole('option', { name: 'Appointment Set' })).toBeInTheDocument()
    expect(screen.getByRole('option', { name: 'Closed Won' })).toBeInTheDocument()
    expect(screen.getByRole('option', { name: 'Closed Lost' })).toBeInTheDocument()
  })

  it('shouldShowAllStatusesWhenClosedLeadCanBeManuallyReopened', async () => {
    render(
      <LeadDetailPanel
        lead={{ ...leadDetail, status: 'CLOSED_WON' }}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    await userEvent.click(screen.getByRole('button', { name: 'Change Status' }))
    await userEvent.click(
      within(await screen.findByRole('dialog', { name: 'Change lead status' })).getByLabelText('Lead status'),
    )

    expect(await screen.findByRole('option', { name: 'Closed Won' })).toBeInTheDocument()
    expect(screen.getByRole('option', { name: 'Contacted' })).toBeInTheDocument()
    expect(screen.getByRole('option', { name: 'Closed Lost' })).toBeInTheDocument()
  })

  it('shouldShowValidationErrorWhenStatusReasonIsTooLong', async () => {
    const onStatusChange = vi.fn()
    render(
      <LeadDetailPanel
        lead={leadDetail}
        referenceData={referenceData}
        canAssign
        canUpdateStatus
        onStatusChange={onStatusChange}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    await userEvent.click(screen.getByRole('button', { name: 'Change Status' }))
    const dialog = await screen.findByRole('dialog', { name: 'Change lead status' })
    await userEvent.click(within(dialog).getByLabelText('Lead status'))
    await userEvent.click(await screen.findByRole('option', { name: 'Contacted' }))
    fireEvent.change(within(dialog).getByLabelText('Status reason'), { target: { value: 'a'.repeat(2001) } })
    await userEvent.click(within(dialog).getByRole('button', { name: 'Save Status' }))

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
        canUpdateStatus
        onStatusChange={vi.fn()}
        onAssign={vi.fn()}
        onLogActivity={vi.fn()}
      />,
    )

    expect(screen.getByText('Status changed from New to Contacted')).toBeInTheDocument()
    expect(screen.getByText('Customer replied by email')).toBeInTheDocument()
  })
})

function leadWithManyActivities(): LeadDetailResponse {
  return {
    ...leadDetail,
    activities: Array.from({ length: 12 }, (_, index) => ({
      ...leadDetail.activities[0],
      id: `90000000-0000-0000-0000-${String(index + 1).padStart(12, '0')}`,
      summary: `Timeline activity ${String(index + 1).padStart(2, '0')}`,
      occurredAt: `2026-05-29T${String(8 + index).padStart(2, '0')}:10:00Z`,
      createdAt: `2026-05-29T${String(8 + index).padStart(2, '0')}:11:00Z`,
    })),
  }
}

function leadWithPendingClosureRequest(): LeadDetailResponse {
  return {
    ...leadDetail,
    pendingClosureRequest: {
      id: '92000000-0000-0000-0000-000000000001',
      leadId: leadDetail.id,
      requestedStatus: 'CLOSED_LOST',
      reason: 'Customer bought elsewhere',
      requestedByUserId: referenceData.salesUsers[0].id,
      requestedByDisplayName: 'Alice Sales',
      status: 'PENDING',
      reviewedByUserId: null,
      reviewedByDisplayName: null,
      reviewedAt: null,
      reviewerNote: null,
      createdAt: '2026-06-05T09:00:00Z',
      updatedAt: '2026-06-05T09:00:00Z',
    },
  }
}
