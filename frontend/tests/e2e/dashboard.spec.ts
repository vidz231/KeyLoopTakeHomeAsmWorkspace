import { test, expect, type Page } from '@playwright/test'
import {
  envelope,
  leadDetail,
  leadsPage,
  miaManager,
  notificationsPage,
  referenceData,
  statusNotification,
  summary,
} from '../../src/test/fixtures'
import { shortDateTime } from '../../src/lib/format'
import type {
  CurrentUserResponse,
  LeadDetailResponse,
  LeadNotificationResponse,
  LeadSummaryResponse,
  NotificationListResponse,
} from '../../src/features/leads/types'

test('givenAuthenticatedManagerWhenDashboardLoadsThenInboxRendersWithoutDetailSheet', async ({ page }) => {
  await installApiMocks(page)
  await page.goto('/')

  await expect(page.getByRole('heading', { name: 'Lead Inbox' })).toBeVisible()
  await expect(page.getByText('Sam Taylor').first()).toBeVisible()
  await expect(page.getByText('2025 BMW i4').first()).toBeVisible()
  await expect(page.getByRole('table').getByText('Sent initial email')).toBeVisible()
  await expect(page.getByRole('table').getByText('Not scheduled')).toBeVisible()
  await expect(page.getByRole('table').getByText(shortDateTime(leadDetail.nextOpenFollowUp?.dueAt))).toBeVisible()
  await expect(page.getByRole('table').getByText('Open')).toBeVisible()
  await expect(page.locator('[data-slot="sheet-content"]')).toHaveCount(0)
  await expect(page.getByText('Activity Timeline')).toHaveCount(0)
})

test('givenDesktopDashboardWhenViewDetailsClickedThenLeadDetailSheetOpens', async ({ page }) => {
  await installApiMocks(page)
  await page.goto('/')

  await page.getByRole('button', { name: 'View details for Sam Taylor' }).click()

  await expect(page.getByRole('dialog', { name: 'Lead detail' })).toBeVisible()
  await expect(page.locator('[data-slot="sheet-content"]')).toBeVisible()
  await expect(page.getByText('Activity Timeline')).toBeVisible()
})

test('givenLeadSelectedWhenStatusUpdatedThroughActionDialogThenTableAndDetailRefresh', async ({ page }) => {
  await installApiMocks(page)
  await page.goto('/')

  await page.getByRole('button', { name: 'View details for Sam Taylor' }).click()
  await expect(page.getByRole('dialog', { name: 'Lead detail' })).toBeVisible()
  await page.getByRole('button', { name: 'Change Status' }).click()
  const statusDialog = page.getByRole('dialog', { name: 'Change lead status' })
  await expect(statusDialog).toBeVisible()
  await statusDialog.getByLabel('Lead status').click()
  await page.getByRole('option', { name: 'Contacted' }).click()
  await statusDialog.getByLabel('Status reason').fill('Customer confirmed email follow-up.')
  await statusDialog.getByRole('button', { name: 'Save Status' }).click()

  await expect(page.getByText('Lead status updated')).toBeVisible()
  await expect(page.getByText('Contacted').first()).toBeVisible()
  await expect(activityTimeline(page).getByText('Status changed from New to Contacted', { exact: true })).toBeVisible()
  await expect(page.getByText('Customer confirmed email follow-up.')).toBeVisible()
})

test('givenUserCannotUpdateStatusWhenLeadDetailLoadsThenStatusEditorIsHidden', async ({ page }) => {
  await installApiMocks(page, { loginUser: websiteIntegrationUser })
  await page.goto('/')

  await page.getByRole('button', { name: 'View details for Sam Taylor' }).click()

  const detailSheet = page.getByRole('dialog', { name: 'Lead detail' })
  await expect(detailSheet).toBeVisible()
  await expect(detailSheet.getByText('Current status')).toBeVisible()
  await expect(detailSheet.getByText('New')).toHaveCount(2)
  await expect(detailSheet.getByRole('button', { name: 'Change Status' })).toHaveCount(0)
  await expect(detailSheet.getByRole('button', { name: 'Update' })).toHaveCount(0)
  await expect(detailSheet.getByLabel('Lead status')).toHaveCount(0)
  await expect(detailSheet.getByText('Assign To')).toBeVisible()
})

test('givenActivityTimelineHasManyItemsWhenDashboardLoadsThenTimelineScrollsInsideFixedHeight', async ({ page }) => {
  await installApiMocks(page, { lead: leadWithManyActivities() })
  await page.goto('/')

  await page.getByRole('button', { name: 'View details for Sam Taylor' }).click()
  const timeline = page.getByTestId('activity-timeline-scroll')
  await expect(timeline).toBeVisible()
  await expect(timeline).toHaveCSS('overflow-y', 'auto')

  const metrics = await timeline.evaluate((element) => ({
    clientHeight: element.clientHeight,
    scrollHeight: element.scrollHeight,
  }))
  expect(metrics.clientHeight).toBeGreaterThan(250)
  expect(metrics.scrollHeight).toBeGreaterThan(metrics.clientHeight)
})

test('givenLeadDetailSheetOpenWhenRealtimeStatusEventArrivesThenTableAndSheetRefresh', async ({ page }) => {
  const api = await installApiMocks(page)
  await page.goto('/')

  await page.getByRole('button', { name: 'View details for Sam Taylor' }).click()
  await expect(page.getByRole('dialog', { name: 'Lead detail' })).toBeVisible()
  await expect(page.getByText('Sam Taylor').first()).toBeVisible()
  api.setLeadStatus('CONTACTED')
  await emitLeadRealtimeEvent(page, {
    eventId: '95000000-0000-0000-0000-000000000001',
    leadId: leadDetail.id,
    changeType: 'STATUS_CHANGED',
    changedAt: '2026-05-29T09:00:00Z',
    status: 'CONTACTED',
  })

  await expect(page.getByText('Contacted').first()).toBeVisible()
  await page.getByRole('button', { name: 'Change Status' }).click()
  await page.getByRole('dialog', { name: 'Change lead status' }).getByLabel('Lead status').click()
  await expect(page.getByRole('option', { name: 'Contacted' })).toBeVisible()
})

test('givenActivityDialogSubmittedWhenApiSucceedsThenTimelineAndToastUpdate', async ({ page }) => {
  await installApiMocks(page)
  await page.goto('/')

  await page.getByRole('button', { name: 'View details for Sam Taylor' }).click()
  await expect(page.getByRole('dialog', { name: 'Lead detail' })).toBeVisible()
  await page.getByRole('button', { name: 'Log Activity' }).click()
  const activityDialog = page.getByRole('dialog', { name: 'Log activity' })
  await expect(activityDialog).toBeVisible()
  await activityDialog.getByRole('textbox', { name: 'Summary' }).fill('Called customer from dashboard')
  await activityDialog.getByRole('button', { name: 'Save Activity' }).click()

  await expect(page.getByText('Activity logged')).toBeVisible()
  await expect(activityTimeline(page).getByText('Called customer from dashboard', { exact: true })).toBeVisible()
})

test('givenClosedStatusSelectedWhenConfirmationAcceptedThenLeadStatusUpdates', async ({ page }) => {
  await installApiMocks(page)
  await page.goto('/')

  await page.getByRole('button', { name: 'View details for Sam Taylor' }).click()
  await expect(page.getByRole('dialog', { name: 'Lead detail' })).toBeVisible()
  await page.getByRole('button', { name: 'Change Status' }).click()
  const statusDialog = page.getByRole('dialog', { name: 'Change lead status' })
  await statusDialog.getByLabel('Lead status').click()
  await page.getByRole('option', { name: 'Closed Lost' }).click()
  await statusDialog.getByRole('button', { name: 'Save Status' }).click()

  const confirmDialog = page.getByRole('dialog', { name: 'Confirm status change' })
  await expect(confirmDialog).toBeVisible()
  await expect(confirmDialog.getByText('Sam Taylor will be marked as Closed Lost.')).toBeVisible()
  await confirmDialog.getByRole('button', { name: 'Confirm Status Change' }).click()

  await expect(page.getByText('Lead status updated')).toBeVisible()
  await expect(page.getByText('Closed Lost').first()).toBeVisible()
  await expect(activityTimeline(page).getByText('Status changed from New to Closed Lost', { exact: true })).toBeVisible()
})

test('givenAuthenticatedManagerWhenHeaderSearchEnteredThenInboxRequestsQueryAndShowsFilteredResults', async ({ page }) => {
  const api = await installApiMocks(page)
  await page.goto('/')

  await page.getByRole('button', { name: 'Next page' }).click()
  await expect.poll(() => latestLeadSearch(api)).toContain('page=1')

  await page.getByRole('textbox', { name: 'Search leads' }).fill('Sam')

  await expect.poll(() => latestLeadSearch(api)).toContain('q=Sam&page=0&limit=10')
  await expect(page.getByText('Sam Taylor').first()).toBeVisible()
  await expect(page.getByText('Jordan Morgan')).not.toBeVisible()
})

test('givenDashboardUrlHasStateWhenPageLoadsThenInboxAndDetailStateAreRestored', async ({ page }) => {
  const api = await installApiMocks(page)
  await page.goto(`/?external=keep&status=NEW&sourceCode=WEB&page=1&leadId=${leadDetail.id}`)

  await expect(page.locator('main h1')).toHaveText('Lead Inbox')
  await expect(page.getByRole('dialog', { name: 'Lead detail' })).toBeVisible()
  await expect(page.getByText('Activity Timeline')).toBeVisible()
  await expect.poll(() => latestLeadParam(api, 'status')).toBe('NEW')
  await expect.poll(() => latestLeadParam(api, 'sourceCode')).toBe('WEB')
  await expect.poll(() => latestLeadParam(api, 'page')).toBe('1')
  await expect.poll(() => latestLeadParam(api, 'limit')).toBe('10')
  expect(new URL(page.url()).searchParams.get('external')).toBe('keep')
})

test('givenDashboardFiltersChangeWhenUserUsesControlsThenQueryParamsAreUpdated', async ({ page }) => {
  await installApiMocks(page)
  await page.goto('/?external=keep')

  await page.getByRole('button', { name: 'Next page' }).click()
  await expect.poll(() => new URL(page.url()).searchParams.get('page')).toBe('1')

  await page.getByRole('textbox', { name: 'Search leads' }).fill('Sam')

  await expect.poll(() => new URL(page.url()).searchParams.get('q')).toBe('Sam')
  expect(new URL(page.url()).searchParams.get('page')).toBeNull()
  expect(new URL(page.url()).searchParams.get('external')).toBe('keep')

  await page.getByRole('button', { name: 'View details for Sam Taylor' }).click()

  await expect.poll(() => new URL(page.url()).searchParams.get('leadId')).toBe(leadDetail.id)
})

test('givenBrowserBackAfterStateChangeWhenNavigationOccursThenPreviousDashboardStateIsRestored', async ({ page }) => {
  await installApiMocks(page)
  await page.goto('/')

  await page.getByRole('button', { name: 'Next page' }).click()
  await expect.poll(() => new URL(page.url()).searchParams.get('page')).toBe('1')

  await page.getByRole('button', { name: 'View details for Sam Taylor' }).click()
  await expect.poll(() => new URL(page.url()).searchParams.get('leadId')).toBe(leadDetail.id)
  await expect(page.getByRole('dialog', { name: 'Lead detail' })).toBeVisible()

  await page.goBack()

  await expect.poll(() => new URL(page.url()).searchParams.get('page')).toBe('1')
  await expect.poll(() => new URL(page.url()).searchParams.get('leadId')).toBeNull()
  await expect(page.locator('[data-slot="sheet-content"]')).toHaveCount(0)

  await page.goBack()

  await expect.poll(() => new URL(page.url()).searchParams.get('page')).toBeNull()
  await expect.poll(() => new URL(page.url()).searchParams.get('leadId')).toBeNull()
})

test('givenHeaderSearchHasNoMatchesWhenDashboardUpdatesThenEmptyStateAndClearFiltersAreShown', async ({ page }) => {
  const api = await installApiMocks(page)
  await page.goto('/')

  await page.getByRole('textbox', { name: 'Search leads' }).fill('zzzz-no-match')

  await expect.poll(() => latestLeadSearch(api)).toContain('q=zzzz-no-match&page=0&limit=10')
  await expect(page.getByRole('heading', { name: 'No leads found' })).toBeVisible()
  await expect(page.getByText('No leads match the current search or filters.')).toBeVisible()
  await expect(page.getByRole('button', { name: 'Clear filters' }).first()).toBeEnabled()
})

test('givenClearFiltersClickedWhenFiltersAreActiveThenLeadRowsReturn', async ({ page }) => {
  const api = await installApiMocks(page)
  await page.goto('/')

  await page.getByRole('textbox', { name: 'Search leads' }).fill('zzzz-no-match')
  await expect(page.getByRole('heading', { name: 'No leads found' })).toBeVisible()

  await page.getByRole('button', { name: 'Clear filters' }).first().click()

  await expect.poll(() => latestLeadSearch(api)).toContain('page=0&limit=10')
  await expect.poll(() => latestLeadSearch(api)).not.toContain('q=')
  await expect(page.getByRole('textbox', { name: 'Search leads' })).toHaveValue('')
  await expect(page.getByText('Sam Taylor').first()).toBeVisible()
  await expect(page.getByText('Jordan Morgan').first()).toBeVisible()
})

test('givenHeaderSearchClearedWhenInboxReloadsThenQueryIsRemovedAndUnfilteredLeadsReturn', async ({ page }) => {
  const api = await installApiMocks(page)
  await page.goto('/')

  await page.getByRole('textbox', { name: 'Search leads' }).fill('Sam')
  await expect.poll(() => latestLeadSearch(api)).toContain('q=Sam&page=0&limit=10')

  await page.getByRole('textbox', { name: 'Search leads' }).clear()

  await expect.poll(() => latestLeadSearch(api)).toContain('page=0&limit=10')
  await expect.poll(() => latestLeadSearch(api)).not.toContain('q=')
  await expect(page.getByText('Sam Taylor').first()).toBeVisible()
  await expect(page.getByText('Jordan Morgan').first()).toBeVisible()
})

test('givenMobileViewportWhenDashboardLoadsThenNoDeadMenuControlIsShown', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 })
  await installApiMocks(page)
  await page.goto('/')

  await expect(page.getByRole('heading', { name: 'Lead Inbox' })).toBeVisible()
  await expect(page.getByRole('button', { name: 'Open menu' })).toHaveCount(0)
  await expect(page.getByRole('button', { name: 'Pipeline' })).toHaveCount(0)
  await expect(page.getByRole('button', { name: 'Follow-ups', exact: true })).toHaveCount(0)
  await expect(page.getByRole('button', { name: 'Settings' })).toHaveCount(0)
})

test('givenMobileViewportWhenViewDetailsClickedThenLeadDetailSheetOpens', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 })
  await installApiMocks(page)
  await page.goto('/')

  await expect(page.getByTestId('mobile-lead-list')).toBeVisible()
  await page.getByRole('button', { name: 'View details for Sam Taylor' }).click()

  await expect(page.getByRole('dialog', { name: 'Lead detail' })).toBeVisible()
  await expect(page.getByText('Activity Timeline')).toBeVisible()
  await expect(page.locator('[data-slot="sheet-content"]')).toBeVisible()
})

test('givenFilterBarSearchChangedWhenHeaderSearchVisibleThenBothInputsStaySynchronized', async ({ page }) => {
  const api = await installApiMocks(page)
  await page.goto('/')

  await page.getByRole('textbox', { name: 'Search', exact: true }).fill('WBA000')

  await expect(page.getByRole('textbox', { name: 'Search leads' })).toHaveValue('WBA000')
  await expect.poll(() => latestLeadSearch(api)).toContain('q=WBA000&page=0&limit=10')
})

test('givenUnauthenticatedUserWhenLoginPageLoadsThenRegisterSectionIsNotShown', async ({ page }) => {
  await installApiMocks(page, { startUnauthenticated: true })
  await page.goto('/')

  await expect(page.getByRole('heading', { name: 'Sign in' })).toBeVisible()
  await expect(page.locator('main > aside')).toHaveCount(0)
  await expect(page.getByRole('heading', { name: 'Create account' })).toHaveCount(0)
  await expect(page.getByText('Admins add Sales and Manager accounts after sign in.')).toHaveCount(0)
  await expect(page.getByText('Created by admin')).toHaveCount(0)
  await expect(page.getByText('staff@dealership.com')).toHaveCount(0)
  await expect(page.getByText('Sales or Manager')).toHaveCount(0)
  await expect(page.getByText('Website integration users remain API-only and cannot sign in here.')).toHaveCount(0)
})

test('givenAdminLogsInWhenCreatingManagerThenNewManagerCanLogin', async ({ page }) => {
  await installApiMocks(page, { startUnauthenticated: true, loginUser: andyAdmin })
  await page.goto('/')

  await expect(page.getByRole('heading', { name: 'Sign in' })).toBeVisible()
  await page.getByRole('button', { name: 'Sign in' }).click()
  await expect(page.getByRole('heading', { name: 'Lead Inbox' })).toBeVisible()

  await page.getByRole('button', { name: 'Create account' }).click()
  await page.getByLabel('Email').fill('created.manager@example.com')
  await page.getByLabel('Display name').fill('Created Manager')
  await page.getByLabel('Role').click()
  await page.getByRole('option', { name: 'Manager' }).click()
  await page.getByLabel('Password', { exact: true }).fill('CreatedDemo!2026')
  await page.getByLabel('Confirm password').fill('CreatedDemo!2026')
  await page.getByRole('button', { name: 'Create account' }).last().click()
  await expect(page.getByText('Created Manager created')).toBeVisible()

  await page.getByRole('button', { name: 'Sign out' }).click()
  await expect(page.getByRole('heading', { name: 'Sign in' })).toBeVisible()
  await page.getByLabel('Email').fill('created.manager@example.com')
  await page.getByLabel('Password').fill('CreatedDemo!2026')
  await page.getByRole('button', { name: 'Sign in' }).click()

  await expect(page.getByText('Created Manager').first()).toBeVisible()
})

const andyAdmin: CurrentUserResponse = {
  ...miaManager,
  id: '20000000-0000-0000-0000-000000000004',
  displayName: 'Andy Admin',
  email: 'andy.admin@example.com',
  role: 'ADMIN',
}

const websiteIntegrationUser: CurrentUserResponse = {
  ...miaManager,
  id: '20000000-0000-0000-0000-000000000006',
  displayName: 'Website Integration',
  email: 'website@example.com',
  role: 'WEBSITE_INTEGRATION',
}

type ApiMocks = {
  leadRequests: URL[]
  setLeadStatus: (status: LeadDetailResponse['status']) => void
}

async function installApiMocks(
  page: Page,
  options: {
    startUnauthenticated?: boolean
    loginUser?: CurrentUserResponse
    lead?: LeadDetailResponse
  } = {},
): Promise<ApiMocks> {
  await installRealtimeEventSource(page)
  let currentLead: LeadDetailResponse = options.lead ?? leadDetail
  let currentLeads: LeadSummaryResponse[] = [currentLead, jordanLead]
  let currentNotifications: NotificationListResponse = notificationsPage
  let currentUser = options.loginUser ?? miaManager
  let isAuthenticated = !options.startUnauthenticated
  let createdUser: CurrentUserResponse | undefined
  const leadRequests: URL[] = []

  await page.route('**/api/v1/auth/csrf', async (route) => {
    await route.fulfill({
      json: envelope({
        headerName: 'X-CSRF-TOKEN',
        parameterName: '_csrf',
        token: 'csrf-token',
      }),
    })
  })

  await page.route('**/api/v1/auth/login', async (route) => {
    const body = route.request().postDataJSON() as { email: string }
    if (createdUser && body.email === createdUser.email) {
      currentUser = createdUser
    } else {
      currentUser = options.loginUser ?? miaManager
    }
    isAuthenticated = true
    await route.fulfill({ json: envelope(currentUser) })
  })

  await page.route('**/api/v1/auth/logout', async (route) => {
    isAuthenticated = false
    await route.fulfill({ json: envelope(null) })
  })

  await page.route('**/api/v1/me', async (route) => {
    if (!isAuthenticated) {
      await route.fulfill({
        status: 401,
        json: {
          status: 401,
          message: 'Authentication required',
          requestId: 'e2e-request',
        },
      })
      return
    }
    await route.fulfill({ json: envelope(currentUser) })
  })
  await page.route('**/api/v1/reference-data', async (route) => {
    await route.fulfill({ json: envelope(referenceData) })
  })
  await page.route(/\/api\/v1\/notifications(\?.*)?$/, async (route) => {
    await route.fulfill({ json: envelope(notificationsPage) })
  })
  await page.route('**/api/v1/notifications/read-all', async (route) => {
    await route.fulfill({ json: envelope({ markedRead: notificationsPage.unreadCount, unreadCount: 0 }) })
  })
  await page.route('**/api/v1/notifications/*/read', async (route) => {
    const notificationId = route.request().url().split('/').at(-2)
    const notification =
      notificationsPage.items.find((item) => item.notificationId === notificationId) ?? notificationsPage.items[0]
    await route.fulfill({ json: envelope({ ...notification, readAt: '2026-06-05T09:05:00Z' }) })
  })
  await page.route('**/api/v1/leads/dashboard-summary', async (route) => {
    await route.fulfill({ json: envelope(summary) })
  })
  await page.route(/\/api\/v1\/notifications(\?.*)?$/, async (route) => {
    await route.fulfill({ json: envelope(currentNotifications) })
  })
  await page.route('**/api/v1/notifications/*/read', async (route) => {
    const readNotification: LeadNotificationResponse = {
      ...statusNotification,
      readAt: new Date().toISOString(),
    }
    currentNotifications = {
      ...notificationsPage,
      items: [readNotification],
      unreadCount: 0,
    }
    await route.fulfill({ json: envelope(readNotification) })
  })
  await page.route('**/api/v1/notifications/read-all', async (route) => {
    currentNotifications = {
      ...notificationsPage,
      items: [
        {
          ...statusNotification,
          readAt: new Date().toISOString(),
        },
      ],
      unreadCount: 0,
    }
    await route.fulfill({ json: envelope({ markedRead: 1, unreadCount: 0 }) })
  })
  await page.route(/\/api\/v1\/leads(\?.*)?$/, async (route) => {
    if (route.request().method() === 'POST') {
      await route.fulfill({ json: envelope(currentLead) })
      return
    }
    const url = new URL(route.request().url())
    leadRequests.push(url)
    const query = url.searchParams.get('q')
    const visibleLeads = query
      ? currentLeads.filter((lead) => matchesLeadSearch(lead, query))
      : currentLeads
    const pageNumber = Number(url.searchParams.get('page') ?? 0)
    const limit = Number(url.searchParams.get('limit') ?? 10)
    await route.fulfill({
      json: envelope({
        ...leadsPage,
        items: visibleLeads,
        page: pageNumber,
        limit,
        totalItems: visibleLeads.length,
        totalPages: Math.max(1, Math.ceil(visibleLeads.length / limit)),
        hasMore: query ? false : pageNumber === 0,
      }),
    })
  })
  await page.route('**/api/v1/leads/*/status', async (route) => {
    const body = route.request().postDataJSON() as {
      status: LeadDetailResponse['status']
      reason?: string
    }
    const previousStatus = currentLead.status
    const statusActivity: LeadDetailResponse['activities'][number] = {
      id: crypto.randomUUID(),
      actorUserId: miaManager.id,
      actorDisplayName: miaManager.displayName,
      type: 'STATUS_CHANGE',
      summary: `Status changed from ${previousStatus} to ${body.status}`,
      notes: body.reason,
      occurredAt: '2026-05-29T09:00:00Z',
      nextFollowUpAt: null,
      previousStatus,
      newStatus: body.status,
      createdAt: '2026-05-29T09:00:01Z',
    }
    currentLead = {
      ...currentLead,
      status: body.status,
      activities: [...currentLead.activities, statusActivity],
      lastActivity: statusActivity,
    }
    currentLeads = currentLeads.map((lead) =>
      lead.id === currentLead.id ? { ...lead, status: body.status, lastActivity: statusActivity } : lead,
    )
    await route.fulfill({ json: envelope(currentLead) })
  })
  await page.route('**/api/v1/leads/*/assignment', async (route) => {
    await route.fulfill({ json: envelope(currentLead.activeAssignment) })
  })
  await page.route('**/api/v1/users', async (route) => {
    const body = route.request().postDataJSON() as {
      email: string
      displayName: string
      role: CurrentUserResponse['role']
    }
    createdUser = {
      ...miaManager,
      id: crypto.randomUUID(),
      email: body.email,
      displayName: body.displayName,
      role: body.role,
    }
    await route.fulfill({
      json: envelope({
        id: createdUser.id,
        email: createdUser.email,
        displayName: createdUser.displayName,
        role: createdUser.role,
      }),
    })
  })
  await page.route('**/api/v1/leads/*/activities', async (route) => {
    const body = route.request().postDataJSON() as {
      type: LeadDetailResponse['activities'][number]['type']
      summary: string
      notes?: string
      occurredAt?: string
    }
    const activity: LeadDetailResponse['activities'][number] = {
      id: crypto.randomUUID(),
      actorUserId: miaManager.id,
      actorDisplayName: miaManager.displayName,
      type: body.type,
      summary: body.summary,
      notes: body.notes,
      occurredAt: body.occurredAt ?? new Date().toISOString(),
      nextFollowUpAt: null,
      previousStatus: null,
      newStatus: null,
      createdAt: new Date().toISOString(),
    }
    currentLead = {
      ...currentLead,
      activities: [...currentLead.activities, activity],
      lastActivity: activity,
    }
    currentLeads = currentLeads.map((lead) =>
      lead.id === currentLead.id ? { ...lead, lastActivity: activity } : lead,
    )
    await route.fulfill({ json: envelope(currentLead.activities.at(-1)) })
  })
  await page.route('**/api/v1/leads/70000000-0000-0000-0000-000000000001', async (route) => {
    await route.fulfill({ json: envelope(currentLead) })
  })
  await page.route('**/api/v1/leads/70000000-0000-0000-0000-000000000002', async (route) => {
    await route.fulfill({ json: envelope({ ...leadDetail, ...jordanLead }) })
  })

  return {
    leadRequests,
    setLeadStatus(status: LeadDetailResponse['status']) {
      currentLead = { ...currentLead, status }
      currentLeads = currentLeads.map((lead) =>
        lead.id === currentLead.id ? { ...lead, status } : lead,
      )
    },
  }
}

function latestLeadSearch(api: ApiMocks) {
  const latest = api.leadRequests.at(-1)
  return latest ? latest.searchParams.toString() : ''
}

function latestLeadParam(api: ApiMocks, key: string) {
  return api.leadRequests.at(-1)?.searchParams.get(key)
}

function activityTimeline(page: Page) {
  return page.getByRole('heading', { name: 'Activity Timeline' }).locator('..')
}

function leadWithManyActivities(): LeadDetailResponse {
  const activities = Array.from({ length: 18 }, (_, index) => ({
    ...leadDetail.activities[0],
    id: `90000000-0000-0000-0000-${String(index + 1).padStart(12, '0')}`,
    summary: `Long timeline activity ${String(index + 1).padStart(2, '0')}`,
    occurredAt: `2026-05-29T08:${String(index).padStart(2, '0')}:00Z`,
    createdAt: `2026-05-29T08:${String(index).padStart(2, '0')}:01Z`,
  }))
  return {
    ...leadDetail,
    activities,
    lastActivity: activities[activities.length - 1],
  }
}

function matchesLeadSearch(lead: LeadSummaryResponse, query: string) {
  const normalizedQuery = query.toLowerCase()
  return [
    lead.customer.firstName,
    lead.customer.lastName,
    lead.customer.email,
    lead.customer.phone,
    lead.vehicle.vin,
    lead.vehicle.make,
    lead.vehicle.model,
  ]
    .filter(Boolean)
    .some((value) => value?.toLowerCase().includes(normalizedQuery))
}

const jordanLead: LeadSummaryResponse = {
  ...leadDetail,
  id: '70000000-0000-0000-0000-000000000002',
  customer: {
    ...leadDetail.customer,
    id: '40000000-0000-0000-0000-000000000002',
    firstName: 'Jordan',
    lastName: 'Morgan',
    email: 'jordan.morgan@example.com',
    phone: '+442222222222',
  },
  vehicle: {
    ...leadDetail.vehicle,
    id: '50000000-0000-0000-0000-000000000002',
    vin: 'WVW00000000000002',
    make: 'Volkswagen',
    model: 'Golf',
    modelYear: 2024,
    registrationNumber: 'KL24 JOR',
  },
  lastActivity: null,
  nextOpenFollowUp: null,
  nextFollowUpAt: null,
}

async function installRealtimeEventSource(page: Page) {
  await page.addInitScript(() => {
    type KeyloopWindow = Window & typeof globalThis & {
      __keyloopEventSources?: EventTarget[]
    }

    class MockEventSource extends EventTarget {
      readonly url: string
      readonly withCredentials: boolean
      onopen: ((event: Event) => void) | null = null

      constructor(url: string, options?: EventSourceInit) {
        super()
        this.url = url
        this.withCredentials = Boolean(options?.withCredentials)
        const keyloopWindow = window as KeyloopWindow
        keyloopWindow.__keyloopEventSources = keyloopWindow.__keyloopEventSources ?? []
        keyloopWindow.__keyloopEventSources.push(this)
        setTimeout(() => this.onopen?.(new Event('open')), 0)
      }

      close() {
        return undefined
      }
    }

    Object.defineProperty(window, 'EventSource', {
      configurable: true,
      value: MockEventSource,
    })
  })
}

async function emitLeadRealtimeEvent(page: Page, event: {
  eventId: string
  leadId: string
  changeType: 'STATUS_CHANGED'
  changedAt: string
  status: LeadDetailResponse['status']
}) {
  await page.evaluate((leadEvent) => {
    const keyloopWindow = window as Window & typeof globalThis & {
      __keyloopEventSources?: EventTarget[]
    }
    keyloopWindow.__keyloopEventSources?.forEach((source) => {
      source.dispatchEvent(new MessageEvent('lead-changed', { data: JSON.stringify(leadEvent) }))
    })
  }, event)
}
