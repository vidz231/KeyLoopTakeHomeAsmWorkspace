import { render, screen } from '@testing-library/react'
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
})
