import { describe, expect, it } from 'vitest'
import {
  parseLeadDashboardState,
  serializeLeadDashboardState,
} from './lead-dashboard-url-state'

describe('lead-dashboard-url-state', () => {
  it('shouldParseDashboardStateWhenQueryParamsArePresent', () => {
    const state = parseLeadDashboardState(
      '?status=NEW&sourceCode=WEB&campaignId=60000000-0000-0000-0000-000000000001&assignedUserId=20000000-0000-0000-0000-000000000001&followUpDue=true&q=Sam&page=2&leadId=70000000-0000-0000-0000-000000000001',
    )

    expect(state).toEqual({
      filters: {
        status: 'NEW',
        sourceCode: 'WEB',
        campaignId: '60000000-0000-0000-0000-000000000001',
        assignedUserId: '20000000-0000-0000-0000-000000000001',
        followUpDue: true,
        q: 'Sam',
        page: 2,
        limit: 10,
      },
      leadId: '70000000-0000-0000-0000-000000000001',
    })
  })

  it('shouldDefaultDashboardStateWhenQueryParamsAreMissingOrInvalid', () => {
    const state = parseLeadDashboardState(
      '?status=ARCHIVED&sourceCode=&q=&page=-1&leadId=',
    )

    expect(state).toEqual({
      filters: {
        page: 0,
        limit: 10,
      },
    })
  })

  it('shouldSerializeDashboardStateWhenFiltersAndLeadSelectionChange', () => {
    const search = serializeLeadDashboardState(
      {
        filters: {
          status: 'CONTACTED',
          sourceCode: 'WEB',
          campaignId: '60000000-0000-0000-0000-000000000001',
          assignedUserId: '20000000-0000-0000-0000-000000000001',
          followUpDue: true,
          q: 'Sam',
          page: 3,
          limit: 10,
        },
        leadId: '70000000-0000-0000-0000-000000000001',
      },
      '?external=keep&status=NEW&page=1&leadId=stale',
    )

    expect(search).toBe(
      '?external=keep&status=CONTACTED&sourceCode=WEB&campaignId=60000000-0000-0000-0000-000000000001&assignedUserId=20000000-0000-0000-0000-000000000001&followUpDue=true&q=Sam&page=3&leadId=70000000-0000-0000-0000-000000000001',
    )
  })
})
