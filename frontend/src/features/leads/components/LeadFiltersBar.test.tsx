import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { referenceData } from '@/test/fixtures'
import { LeadFiltersBar } from './LeadFiltersBar'

describe('LeadFiltersBar', () => {
  it('shouldClearFiltersWhenClearFiltersClicked', async () => {
    const onClearFilters = vi.fn()

    render(
      <LeadFiltersBar
        filters={{ page: 2, limit: 10, q: 'Sam' }}
        referenceData={referenceData}
        onChange={vi.fn()}
        onClearFilters={onClearFilters}
      />,
    )

    await userEvent.click(screen.getByRole('button', { name: 'Clear filters' }))

    expect(onClearFilters).toHaveBeenCalledOnce()
  })

  it('shouldDisableClearFiltersWhenNoFiltersAreActive', () => {
    render(
      <LeadFiltersBar
        filters={{ page: 0, limit: 10 }}
        referenceData={referenceData}
        onChange={vi.fn()}
        onClearFilters={vi.fn()}
      />,
    )

    expect(screen.getByRole('button', { name: 'Clear filters' })).toBeDisabled()
  })

  it('shouldApplyFollowUpDueFilterWhenDueCheckboxClicked', async () => {
    const onChange = vi.fn()
    render(
      <LeadFiltersBar
        filters={{ page: 2, limit: 10 }}
        referenceData={referenceData}
        onChange={onChange}
        onClearFilters={vi.fn()}
      />,
    )

    await userEvent.click(screen.getByRole('checkbox', { name: 'Due follow-ups' }))

    expect(onChange).toHaveBeenCalledWith({
      page: 0,
      limit: 10,
      followUpDue: true,
    })
  })

  it('shouldApplyClosurePendingFilterWhenPendingClosureCheckboxClicked', async () => {
    const onChange = vi.fn()
    render(
      <LeadFiltersBar
        filters={{ page: 2, limit: 10 }}
        referenceData={referenceData}
        onChange={onChange}
        onClearFilters={vi.fn()}
      />,
    )

    await userEvent.click(screen.getByRole('checkbox', { name: 'Pending closure' }))

    expect(onChange).toHaveBeenCalledWith({
      page: 0,
      limit: 10,
      closurePending: true,
    })
  })
})
