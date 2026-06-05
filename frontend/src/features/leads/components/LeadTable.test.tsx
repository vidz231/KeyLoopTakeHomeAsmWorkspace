import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { leadsPage } from '@/test/fixtures'
import { LeadTable } from './LeadTable'

describe('LeadTable', () => {
  it('shouldRenderViewDetailsActionWhenLeadsAreDisplayed', () => {
    render(
      <LeadTable
        leads={leadsPage}
        selectedLeadId={undefined}
        onSelectLead={vi.fn()}
        onViewLead={vi.fn()}
        filters={{ page: 0, limit: 10 }}
        onPageChange={vi.fn()}
      />,
    )

    expect(screen.getByRole('button', { name: 'View details for Sam Taylor' })).toBeInTheDocument()
  })

  it('shouldRenderLastActivityAndNextFollowUpWhenLeadsAreDisplayed', () => {
    render(
      <LeadTable
        leads={leadsPage}
        selectedLeadId={undefined}
        onSelectLead={vi.fn()}
        onViewLead={vi.fn()}
        filters={{ page: 0, limit: 10 }}
        onPageChange={vi.fn()}
      />,
    )

    expect(screen.getByText('Sent initial email')).toBeInTheDocument()
    expect(screen.getAllByText(/30 May/)[0]).toBeInTheDocument()
  })

  it('shouldCallViewLeadWhenViewDetailsIsClicked', async () => {
    const onViewLead = vi.fn()
    render(
      <LeadTable
        leads={leadsPage}
        selectedLeadId={undefined}
        onSelectLead={vi.fn()}
        onViewLead={onViewLead}
        filters={{ page: 0, limit: 10 }}
        onPageChange={vi.fn()}
      />,
    )

    await userEvent.click(screen.getByRole('button', { name: 'View details for Sam Taylor' }))

    expect(onViewLead).toHaveBeenCalledWith('70000000-0000-0000-0000-000000000001')
  })
})
