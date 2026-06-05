import { useCallback, useEffect, useRef, useState } from 'react'
import { DEFAULT_LEAD_FILTERS } from './lead-filter-utils'
import type { LeadFilters, LeadStatus } from './types'

export type LeadDashboardUrlState = {
  filters: LeadFilters
  leadId?: string
}

export type LeadDashboardHistoryMode = 'push' | 'replace'

export type LeadFiltersAction =
  | LeadFilters
  | ((current: LeadFilters) => LeadFilters)

const LEAD_STATUSES = new Set<LeadStatus>([
  'NEW',
  'CONTACTED',
  'QUALIFIED',
  'APPOINTMENT_SET',
  'CLOSED_WON',
  'CLOSED_LOST',
])

const DASHBOARD_PARAM_NAMES = [
  'status',
  'sourceCode',
  'campaignId',
  'assignedUserId',
  'followUpDue',
  'q',
  'page',
  'leadId',
]

export function useLeadDashboardUrlState() {
  const [state, setState] = useState<LeadDashboardUrlState>(() =>
    parseLeadDashboardState(currentSearch()),
  )
  const stateRef = useRef(state)

  useEffect(() => {
    stateRef.current = state
  }, [state])

  useEffect(() => {
    const onPopState = () => {
      const next = parseLeadDashboardState(currentSearch())
      stateRef.current = next
      setState(next)
    }

    window.addEventListener('popstate', onPopState)
    return () => window.removeEventListener('popstate', onPopState)
  }, [])

  const commitState = useCallback((
    updater: LeadDashboardUrlState | ((current: LeadDashboardUrlState) => LeadDashboardUrlState),
    mode: LeadDashboardHistoryMode | ((current: LeadDashboardUrlState, next: LeadDashboardUrlState) => LeadDashboardHistoryMode),
  ) => {
    const current = stateRef.current
    const next = normalizeLeadDashboardState(
      typeof updater === 'function' ? updater(current) : updater,
    )

    if (leadDashboardStatesEqual(current, next)) {
      return
    }

    const historyMode = typeof mode === 'function' ? mode(current, next) : mode
    writeLeadDashboardState(next, historyMode)
    stateRef.current = next
    setState(next)
  }, [])

  const setFilters = useCallback((action: LeadFiltersAction) => {
    commitState(
      (current) => ({
        ...current,
        filters: typeof action === 'function' ? action(current.filters) : action,
      }),
      (current, next) =>
        shouldPushFilterChange(current.filters, next.filters) ? 'push' : 'replace',
    )
  }, [commitState])

  const setLeadId = useCallback((
    leadId?: string,
    mode: LeadDashboardHistoryMode = 'push',
  ) => {
    commitState((current) => ({ ...current, leadId }), mode)
  }, [commitState])

  const reset = useCallback(() => {
    commitState({ filters: DEFAULT_LEAD_FILTERS }, 'replace')
  }, [commitState])

  return { state, setFilters, setLeadId, reset }
}

export function parseLeadDashboardState(search: string): LeadDashboardUrlState {
  const params = new URLSearchParams(stripLeadingQuestionMark(search))
  const status = leadStatusParam(params.get('status'))
  const sourceCode = nonBlankParam(params.get('sourceCode'))
  const campaignId = nonBlankParam(params.get('campaignId'))
  const assignedUserId = nonBlankParam(params.get('assignedUserId'))
  const followUpDue = booleanParam(params.get('followUpDue'))
  const q = nonBlankParam(params.get('q'))
  const leadId = nonBlankParam(params.get('leadId'))

  return normalizeLeadDashboardState({
    filters: {
      ...(status ? { status } : {}),
      ...(sourceCode ? { sourceCode } : {}),
      ...(campaignId ? { campaignId } : {}),
      ...(assignedUserId ? { assignedUserId } : {}),
      ...(followUpDue ? { followUpDue } : {}),
      ...(q ? { q } : {}),
      page: pageParam(params.get('page')),
      limit: DEFAULT_LEAD_FILTERS.limit,
    },
    ...(leadId ? { leadId } : {}),
  })
}

export function serializeLeadDashboardState(
  state: LeadDashboardUrlState,
  currentSearch = '',
) {
  const params = new URLSearchParams(stripLeadingQuestionMark(currentSearch))
  const normalized = normalizeLeadDashboardState(state)

  DASHBOARD_PARAM_NAMES.forEach((name) => params.delete(name))

  if (normalized.filters.status) {
    params.set('status', normalized.filters.status)
  }
  if (normalized.filters.sourceCode) {
    params.set('sourceCode', normalized.filters.sourceCode)
  }
  if (normalized.filters.campaignId) {
    params.set('campaignId', normalized.filters.campaignId)
  }
  if (normalized.filters.assignedUserId) {
    params.set('assignedUserId', normalized.filters.assignedUserId)
  }
  if (normalized.filters.followUpDue) {
    params.set('followUpDue', 'true')
  }
  if (normalized.filters.q) {
    params.set('q', normalized.filters.q)
  }
  if (normalized.filters.page > 0) {
    params.set('page', String(normalized.filters.page))
  }
  if (normalized.leadId) {
    params.set('leadId', normalized.leadId)
  }

  const nextSearch = params.toString()
  return nextSearch ? `?${nextSearch}` : ''
}

function normalizeLeadDashboardState(state: LeadDashboardUrlState): LeadDashboardUrlState {
  const filters = normalizeLeadFilters(state.filters)
  const leadId = nonBlankParam(state.leadId)

  return {
    filters,
    ...(leadId ? { leadId } : {}),
  }
}

function normalizeLeadFilters(filters: LeadFilters): LeadFilters {
  const status = leadStatusParam(filters.status)
  const sourceCode = nonBlankParam(filters.sourceCode)
  const campaignId = nonBlankParam(filters.campaignId)
  const assignedUserId = nonBlankParam(filters.assignedUserId)
  const followUpDue = Boolean(filters.followUpDue)
  const q = nonBlankParam(filters.q)

  return {
    ...(status ? { status } : {}),
    ...(sourceCode ? { sourceCode } : {}),
    ...(campaignId ? { campaignId } : {}),
    ...(assignedUserId ? { assignedUserId } : {}),
    ...(followUpDue ? { followUpDue } : {}),
    ...(q ? { q } : {}),
    page: Number.isInteger(filters.page) && filters.page > 0 ? filters.page : 0,
    limit: DEFAULT_LEAD_FILTERS.limit,
  }
}

function shouldPushFilterChange(current: LeadFilters, next: LeadFilters) {
  const normalizedCurrent = normalizeLeadFilters(current)
  const normalizedNext = normalizeLeadFilters(next)

  return (
    normalizedCurrent.page !== normalizedNext.page &&
    normalizedCurrent.status === normalizedNext.status &&
    normalizedCurrent.sourceCode === normalizedNext.sourceCode &&
    normalizedCurrent.campaignId === normalizedNext.campaignId &&
    normalizedCurrent.assignedUserId === normalizedNext.assignedUserId &&
    normalizedCurrent.followUpDue === normalizedNext.followUpDue &&
    normalizedCurrent.q === normalizedNext.q
  )
}

function writeLeadDashboardState(
  state: LeadDashboardUrlState,
  mode: LeadDashboardHistoryMode,
) {
  if (typeof window === 'undefined') {
    return
  }

  const nextSearch = serializeLeadDashboardState(state, window.location.search)
  const currentUrl = `${window.location.pathname}${window.location.search}${window.location.hash}`
  const nextUrl = `${window.location.pathname}${nextSearch}${window.location.hash}`

  if (currentUrl === nextUrl) {
    return
  }

  window.history[mode === 'push' ? 'pushState' : 'replaceState'](null, '', nextUrl)
}

function leadDashboardStatesEqual(
  first: LeadDashboardUrlState,
  second: LeadDashboardUrlState,
) {
  return (
    leadFiltersEqual(first.filters, second.filters) &&
    first.leadId === second.leadId
  )
}

function leadFiltersEqual(first: LeadFilters, second: LeadFilters) {
  const normalizedFirst = normalizeLeadFilters(first)
  const normalizedSecond = normalizeLeadFilters(second)

  return (
    normalizedFirst.status === normalizedSecond.status &&
    normalizedFirst.sourceCode === normalizedSecond.sourceCode &&
    normalizedFirst.campaignId === normalizedSecond.campaignId &&
    normalizedFirst.assignedUserId === normalizedSecond.assignedUserId &&
    normalizedFirst.followUpDue === normalizedSecond.followUpDue &&
    normalizedFirst.q === normalizedSecond.q &&
    normalizedFirst.page === normalizedSecond.page &&
    normalizedFirst.limit === normalizedSecond.limit
  )
}

function leadStatusParam(value?: string | null): LeadStatus | undefined {
  return value && LEAD_STATUSES.has(value as LeadStatus)
    ? (value as LeadStatus)
    : undefined
}

function nonBlankParam(value?: string | null) {
  return value && value.trim() ? value : undefined
}

function booleanParam(value?: string | null) {
  return value === 'true'
}

function pageParam(value: string | null) {
  if (!value) {
    return DEFAULT_LEAD_FILTERS.page
  }

  const page = Number(value)
  return Number.isInteger(page) && page > 0 ? page : DEFAULT_LEAD_FILTERS.page
}

function stripLeadingQuestionMark(search: string) {
  return search.startsWith('?') ? search.slice(1) : search
}

function currentSearch() {
  return typeof window === 'undefined' ? '' : window.location.search
}
