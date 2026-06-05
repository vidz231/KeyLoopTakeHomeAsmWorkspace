import { render, screen, within } from '@testing-library/react'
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
        onClearFilters={vi.fn()}
        filters={{ page: 0, limit: 10 }}
        onPageChange={vi.fn()}
      />,
    )

    expect(screen.getAllByRole('button', { name: 'View details for Sam Taylor' }).length).toBeGreaterThan(0)
  })

  it('shouldRenderLastActivityAndNextFollowUpWhenLeadsAreDisplayed', () => {
    render(
      <LeadTable
        leads={leadsPage}
        selectedLeadId={undefined}
        onSelectLead={vi.fn()}
        onViewLead={vi.fn()}
        onClearFilters={vi.fn()}
        filters={{ page: 0, limit: 10 }}
        onPageChange={vi.fn()}
      />,
    )

    expect(screen.getAllByText('Sent initial email').length).toBeGreaterThan(0)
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
        onClearFilters={vi.fn()}
        filters={{ page: 0, limit: 10 }}
        onPageChange={vi.fn()}
      />,
    )

    await userEvent.click(screen.getAllByRole('button', { name: 'View details for Sam Taylor' })[0])

    expect(onViewLead).toHaveBeenCalledWith('70000000-0000-0000-0000-000000000001')
  })

  it('shouldRenderEmptyStateWhenLeadPageHasNoItems', () => {
    const onClearFilters = vi.fn()
    render(
      <LeadTable
        leads={{ ...leadsPage, items: [], totalItems: 0 }}
        selectedLeadId={undefined}
        onSelectLead={vi.fn()}
        onViewLead={vi.fn()}
        onClearFilters={onClearFilters}
        filters={{ page: 0, limit: 10, q: 'missing' }}
        onPageChange={vi.fn()}
      />,
    )

    expect(screen.getByRole('heading', { name: 'No leads found' })).toBeInTheDocument()
    expect(screen.getByText('No leads match the current search or filters.')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Clear filters' })).toBeEnabled()
  })

  it('shouldRenderVisibleMobileViewDetailsActionWhenLeadListIsMobile', () => {
    render(
      <LeadTable
        leads={leadsPage}
        selectedLeadId={undefined}
        onSelectLead={vi.fn()}
        onViewLead={vi.fn()}
        onClearFilters={vi.fn()}
        filters={{ page: 0, limit: 10 }}
        onPageChange={vi.fn()}
      />,
    )

    expect(
      within(screen.getByTestId('mobile-lead-list')).getByRole('button', {
        name: 'View details for Sam Taylor',
      }),
    ).toBeInTheDocument()
  })
})
