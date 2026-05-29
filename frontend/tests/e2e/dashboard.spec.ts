import { test, expect, type Page } from '@playwright/test'
import {
  envelope,
  leadDetail,
  leadsPage,
  miaManager,
  referenceData,
  summary,
} from '../../src/test/fixtures'
import type { LeadDetailResponse, LeadSummaryResponse } from '../../src/features/leads/types'

test.beforeEach(async ({ page }) => {
  await installApiMocks(page)
})

test('givenManagerPersonaWhenDashboardLoadsThenInboxAndDetailAreRendered', async ({ page }) => {
  await page.goto('/')

  await expect(page.getByRole('heading', { name: 'Lead Inbox' })).toBeVisible()
  await expect(page.getByText('Sam Taylor').first()).toBeVisible()
  await expect(page.getByText('2025 BMW i4').first()).toBeVisible()
  await expect(page.getByText('Activity Timeline')).toBeVisible()
})

test('givenLeadSelectedWhenStatusUpdatedThenTableAndDetailRefresh', async ({ page }) => {
  await page.goto('/')

  await page.getByLabel('Lead status').click()
  await page.getByRole('option', { name: 'Contacted' }).click()

  await expect(page.getByText('Lead status updated')).toBeVisible()
  await expect(page.getByText('Contacted').first()).toBeVisible()
})

test('givenActivitySubmittedWhenApiSucceedsThenTimelineAndToastUpdate', async ({ page }) => {
  await page.goto('/')

  await page.getByRole('textbox', { name: 'Summary' }).fill('Called customer from dashboard')
  await page.getByRole('button', { name: 'Log Activity' }).click()

  await expect(page.getByText('Activity logged')).toBeVisible()
  await expect(page.getByText('Called customer from dashboard')).toBeVisible()
})

async function installApiMocks(page: Page) {
  let currentLead: LeadDetailResponse = leadDetail
  let currentLeads: LeadSummaryResponse[] = [leadDetail]

  await page.route('**/api/v1/me', async (route) => {
    await route.fulfill({ json: envelope(miaManager) })
  })
  await page.route('**/api/v1/reference-data', async (route) => {
    await route.fulfill({ json: envelope(referenceData) })
  })
  await page.route('**/api/v1/leads/dashboard-summary', async (route) => {
    await route.fulfill({ json: envelope(summary) })
  })
  await page.route(/\/api\/v1\/leads(\?.*)?$/, async (route) => {
    if (route.request().method() === 'POST') {
      await route.fulfill({ json: envelope(currentLead) })
      return
    }
    await route.fulfill({
      json: envelope({
        ...leadsPage,
        items: currentLeads,
      }),
    })
  })
  await page.route('**/api/v1/leads/*/status', async (route) => {
    const body = route.request().postDataJSON() as { status: LeadDetailResponse['status'] }
    currentLead = { ...currentLead, status: body.status }
    currentLeads = currentLeads.map((lead) =>
      lead.id === currentLead.id ? { ...lead, status: body.status } : lead,
    )
    await route.fulfill({ json: envelope(currentLead) })
  })
  await page.route('**/api/v1/leads/*/assignment', async (route) => {
    await route.fulfill({ json: envelope(currentLead.activeAssignment) })
  })
  await page.route('**/api/v1/leads/*/activities', async (route) => {
    const body = route.request().postDataJSON() as {
      type: LeadDetailResponse['activities'][number]['type']
      summary: string
      notes?: string
      occurredAt?: string
    }
    currentLead = {
      ...currentLead,
      activities: [
        ...currentLead.activities,
        {
          id: crypto.randomUUID(),
          actorUserId: miaManager.id,
          actorDisplayName: miaManager.displayName,
          type: body.type,
          summary: body.summary,
          notes: body.notes,
          occurredAt: body.occurredAt ?? new Date().toISOString(),
          nextFollowUpAt: null,
          createdAt: new Date().toISOString(),
        },
      ],
    }
    await route.fulfill({ json: envelope(currentLead.activities.at(-1)) })
  })
  await page.route('**/api/v1/leads/70000000-0000-0000-0000-000000000001', async (route) => {
    await route.fulfill({ json: envelope(currentLead) })
  })
}
