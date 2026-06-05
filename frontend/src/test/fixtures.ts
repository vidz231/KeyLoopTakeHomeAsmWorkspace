import type {
  CurrentUserResponse,
  DashboardSummaryResponse,
  LeadDetailResponse,
  LeadNotificationResponse,
  LeadSummaryResponse,
  NotificationListResponse,
  PagedResponse,
  ReferenceDataResponse,
} from '@/features/leads/types'

export const miaManager: CurrentUserResponse = {
  id: '20000000-0000-0000-0000-000000000003',
  displayName: 'Mia Manager',
  email: 'mia.manager@example.com',
  role: 'MANAGER',
  dealership: {
    id: '10000000-0000-0000-0000-000000000001',
    code: 'NORTH',
    name: 'North City Motors',
    timezone: 'Europe/London',
  },
}

export const referenceData: ReferenceDataResponse = {
  currentUser: miaManager,
  salesUsers: [
    {
      id: '20000000-0000-0000-0000-000000000001',
      displayName: 'Alice Sales',
      email: 'alice.sales@example.com',
      role: 'SALES',
    },
    {
      id: '20000000-0000-0000-0000-000000000002',
      displayName: 'Bob Sales',
      email: 'bob.sales@example.com',
      role: 'SALES',
    },
  ],
  sources: [
    {
      id: '30000000-0000-0000-0000-000000000001',
      code: 'WEB',
      name: 'Dealership Website',
      channel: 'WEBSITE',
    },
    {
      id: '30000000-0000-0000-0000-000000000002',
      code: 'PHONE',
      name: 'Phone Enquiry',
      channel: 'PHONE',
    },
  ],
  campaigns: [
    {
      id: '60000000-0000-0000-0000-000000000001',
      name: 'Spring EV Test Drives',
      status: 'ACTIVE',
      startsAt: '2026-03-01T00:00:00Z',
      endsAt: '2026-06-30T23:59:59Z',
    },
  ],
  statuses: [
    { value: 'NEW', label: 'New' },
    { value: 'CONTACTED', label: 'Contacted' },
    { value: 'QUALIFIED', label: 'Qualified' },
    { value: 'APPOINTMENT_SET', label: 'Appointment Set' },
    { value: 'CLOSED_WON', label: 'Closed Won' },
    { value: 'CLOSED_LOST', label: 'Closed Lost' },
  ],
  priorities: [
    { value: 'LOW', label: 'Low' },
    { value: 'NORMAL', label: 'Normal' },
    { value: 'HIGH', label: 'High' },
    { value: 'URGENT', label: 'Urgent' },
  ],
  activityTypes: [
    { value: 'NOTE', label: 'Note' },
    { value: 'CALL', label: 'Call' },
    { value: 'EMAIL', label: 'Email' },
    { value: 'SMS', label: 'Sms' },
    { value: 'MEETING', label: 'Meeting' },
    { value: 'STATUS_CHANGE', label: 'Status Change' },
  ],
}

export const initialActivity: LeadDetailResponse['activities'][number] = {
  id: '90000000-0000-0000-0000-000000000001',
  actorUserId: referenceData.salesUsers[0].id,
  actorDisplayName: 'Alice Sales',
  type: 'EMAIL',
  summary: 'Sent initial email',
  notes: 'Shared test drive booking link.',
  occurredAt: '2026-05-29T08:10:00Z',
  nextFollowUpAt: '2026-05-30T09:00:00Z',
  previousStatus: null,
  newStatus: null,
  createdAt: '2026-05-29T08:11:00Z',
}

export const initialFollowUp: LeadDetailResponse['followUps'][number] = {
  id: '91000000-0000-0000-0000-000000000001',
  leadId: '70000000-0000-0000-0000-000000000001',
  createdFromActivityId: initialActivity.id,
  completionActivityId: null,
  dueAt: '2026-05-30T09:00:00Z',
  status: 'OPEN',
  completedByUserId: null,
  completedByDisplayName: null,
  completedAt: null,
  createdAt: '2026-05-29T08:11:00Z',
  updatedAt: '2026-05-29T08:11:00Z',
}

export const leadSummary: LeadSummaryResponse = {
  id: '70000000-0000-0000-0000-000000000001',
  status: 'NEW',
  priority: 'HIGH',
  customer: {
    id: '40000000-0000-0000-0000-000000000001',
    firstName: 'Sam',
    lastName: 'Taylor',
    email: 'sam.taylor@example.com',
    phone: '+441111111111',
  },
  vehicle: {
    id: '50000000-0000-0000-0000-000000000001',
    vin: 'WBA00000000000001',
    make: 'BMW',
    model: 'i4',
    modelYear: 2025,
    registrationNumber: 'KL25 SAM',
  },
  source: referenceData.sources[0],
  campaign: referenceData.campaigns[0],
  activeAssignment: {
    id: '80000000-0000-0000-0000-000000000001',
    assignedToUserId: referenceData.salesUsers[0].id,
    assignedToDisplayName: 'Alice Sales',
    assignedByUserId: miaManager.id,
    assignedByDisplayName: 'Mia Manager',
    assignedAt: '2026-05-29T08:05:00Z',
    endedAt: null,
  },
  lastActivity: initialActivity,
  nextOpenFollowUp: initialFollowUp,
  pendingClosureRequest: null,
  nextFollowUpAt: initialActivity.nextFollowUpAt ?? null,
  receivedAt: '2026-05-29T08:00:00Z',
  createdAt: '2026-05-29T08:00:00Z',
  updatedAt: '2026-05-29T08:00:00Z',
}

export const leadDetail: LeadDetailResponse = {
  ...leadSummary,
  inquiryMessage: 'Interested in a test drive this weekend.',
  activities: [initialActivity],
  followUps: [initialFollowUp],
}

export const leadsPage: PagedResponse<LeadSummaryResponse> = {
  items: [leadSummary],
  page: 0,
  limit: 10,
  totalItems: 1,
  totalPages: 1,
  hasMore: false,
}

export const summary: DashboardSummaryResponse = {
  totalLeads: 3,
  newLeads: 2,
  contactedLeads: 1,
  unassignedLeads: 1,
  followUpsDue: 0,
  closureRequestsPending: 0,
}

export const statusNotification: LeadNotificationResponse = {
  type: 'LEAD_STATUS_CHANGED',
  notificationId: '95000000-0000-0000-0000-000000000001',
  leadId: leadSummary.id,
  actorUserId: referenceData.salesUsers[0].id,
  payload: {
    customerDisplayName: 'Sam Taylor',
    vehicleDisplayName: '2025 BMW i4',
    previousStatus: 'NEW',
    newStatus: 'CONTACTED',
    actorDisplayName: 'Alice Sales',
  },
  createdAt: '2026-06-05T09:00:00Z',
  readAt: null,
  expiresAt: null,
}

export const notificationsPage: NotificationListResponse = {
  items: [statusNotification],
  page: 0,
  limit: 20,
  totalItems: 1,
  totalPages: 1,
  hasMore: false,
  unreadCount: 1,
}

export function envelope<T>(data: T) {
  return {
    data,
    message: 'OK',
    statusCode: 200,
  }
}
