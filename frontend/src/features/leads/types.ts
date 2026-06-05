export type UserRole = 'WEBSITE_INTEGRATION' | 'SALES' | 'MANAGER' | 'ADMIN'

export type LeadStatus =
  | 'NEW'
  | 'CONTACTED'
  | 'QUALIFIED'
  | 'APPOINTMENT_SET'
  | 'CLOSED_WON'
  | 'CLOSED_LOST'

export type LeadChangeType =
  | 'CREATED'
  | 'STATUS_CHANGED'
  | 'ASSIGNMENT_CHANGED'
  | 'ACTIVITY_LOGGED'
  | 'CLOSURE_REQUESTED'
  | 'CLOSURE_REQUEST_DECIDED'

export type LeadChangedEvent = {
  eventId: string
  leadId: string
  changeType: LeadChangeType
  changedAt: string
  status?: LeadStatus | null
}

export type LeadPriority = 'LOW' | 'NORMAL' | 'HIGH' | 'URGENT'

export type LeadActivityType = 'CALL' | 'EMAIL' | 'SMS' | 'NOTE' | 'MEETING' | 'STATUS_CHANGE'

export type LeadFollowUpStatus = 'OPEN' | 'COMPLETED'

export type LeadClosureRequestStatus = 'PENDING' | 'APPROVED' | 'REJECTED'

export type LeadClosureDecision = 'APPROVE' | 'REJECT'

export type CampaignStatus = 'DRAFT' | 'ACTIVE' | 'PAUSED' | 'ENDED'

export type LeadSourceChannel = 'WEBSITE' | 'PHONE' | 'EMAIL' | 'THIRD_PARTY'

export type DealershipResponse = {
  id: string
  code: string
  name: string
  timezone: string
}

export type CurrentUserResponse = {
  id: string
  displayName: string
  email: string
  role: UserRole
  dealership: DealershipResponse
}

export type EnumOptionResponse = {
  value: string
  label: string
}

export type CustomerResponse = {
  id: string
  firstName: string
  lastName: string
  email?: string | null
  phone?: string | null
}

export type VehicleResponse = {
  id: string
  vin?: string | null
  make: string
  model: string
  modelYear?: number | null
  registrationNumber?: string | null
}

export type LeadSourceResponse = {
  id: string
  code: string
  name: string
  channel: LeadSourceChannel
}

export type CampaignResponse = {
  id: string
  name: string
  status: CampaignStatus
  startsAt?: string | null
  endsAt?: string | null
}

export type LeadAssignmentResponse = {
  id: string
  assignedToUserId: string
  assignedToDisplayName: string
  assignedByUserId: string
  assignedByDisplayName: string
  assignedAt: string
  endedAt?: string | null
}

export type LeadActivityResponse = {
  id: string
  actorUserId: string
  actorDisplayName: string
  type: LeadActivityType
  summary: string
  notes?: string | null
  occurredAt: string
  nextFollowUpAt?: string | null
  previousStatus?: LeadStatus | null
  newStatus?: LeadStatus | null
  createdAt: string
}

export type LeadFollowUpResponse = {
  id: string
  leadId: string
  createdFromActivityId?: string | null
  completionActivityId?: string | null
  dueAt: string
  status: LeadFollowUpStatus
  completedByUserId?: string | null
  completedByDisplayName?: string | null
  completedAt?: string | null
  createdAt: string
  updatedAt: string
}

export type LeadClosureRequestResponse = {
  id: string
  leadId: string
  requestedStatus: Extract<LeadStatus, 'CLOSED_WON' | 'CLOSED_LOST'>
  reason: string
  requestedByUserId: string
  requestedByDisplayName: string
  status: LeadClosureRequestStatus
  reviewedByUserId?: string | null
  reviewedByDisplayName?: string | null
  reviewedAt?: string | null
  reviewerNote?: string | null
  createdAt: string
  updatedAt: string
}

export type LeadSummaryResponse = {
  id: string
  status: LeadStatus
  priority: LeadPriority
  customer: CustomerResponse
  vehicle: VehicleResponse
  source: LeadSourceResponse
  campaign?: CampaignResponse | null
  activeAssignment?: LeadAssignmentResponse | null
  lastActivity: LeadActivityResponse | null
  nextOpenFollowUp?: LeadFollowUpResponse | null
  pendingClosureRequest?: LeadClosureRequestResponse | null
  nextFollowUpAt: string | null
  receivedAt: string
  createdAt: string
  updatedAt: string
}

export type LeadDetailResponse = LeadSummaryResponse & {
  inquiryMessage?: string | null
  activities: LeadActivityResponse[]
  followUps: LeadFollowUpResponse[]
}

export type PagedResponse<T> = {
  items: T[]
  page: number
  limit: number
  totalItems: number
  totalPages: number
  hasMore: boolean
}

export type DashboardSummaryResponse = {
  totalLeads: number
  newLeads: number
  contactedLeads: number
  unassignedLeads: number
  followUpsDue: number
  closureRequestsPending: number
}

export type AppUserOptionResponse = {
  id: string
  displayName: string
  email: string
  role: UserRole
}

export type ReferenceDataResponse = {
  currentUser: CurrentUserResponse
  salesUsers: AppUserOptionResponse[]
  sources: LeadSourceResponse[]
  campaigns: CampaignResponse[]
  statuses: EnumOptionResponse[]
  priorities: EnumOptionResponse[]
  activityTypes: EnumOptionResponse[]
}

export type LoginRequest = {
  email: string
  password: string
}

export type CreateStaffUserRequest = {
  email: string
  displayName: string
  role: Extract<UserRole, 'SALES' | 'MANAGER'>
  password: string
  passwordConfirmation: string
}

export type StaffUserResponse = {
  id: string
  displayName: string
  email: string
  role: Extract<UserRole, 'SALES' | 'MANAGER'>
}

export type LeadFilters = {
  status?: LeadStatus
  sourceCode?: string
  campaignId?: string
  assignedUserId?: string
  followUpDue?: boolean
  closurePending?: boolean
  q?: string
  page: number
  limit: number
}

export type CreateLeadActivityRequest = {
  type: LeadActivityType
  summary: string
  notes?: string
  occurredAt?: string
  nextFollowUpAt?: string
  completedFollowUpId?: string
}

export type UpdateLeadStatusRequest = {
  status: LeadStatus
  reason?: string
}

export type CreateLeadClosureRequestRequest = {
  requestedStatus: Extract<LeadStatus, 'CLOSED_WON' | 'CLOSED_LOST'>
  reason: string
}

export type ReviewLeadClosureRequestRequest = {
  decision: LeadClosureDecision
  reviewerNote?: string
}

export type CreateLeadRequest = {
  customer: {
    firstName: string
    lastName: string
    email?: string
    phone?: string
  }
  vehicle: {
    vin?: string
    make: string
    model: string
    modelYear?: number
    registrationNumber?: string
  }
  sourceCode: string
  campaignId?: string
  priority?: LeadPriority
  inquiryMessage?: string
  receivedAt?: string
}

export type LeadStatusNotificationPayload = {
  customerDisplayName: string
  vehicleDisplayName: string
  previousStatus: LeadStatus
  newStatus: LeadStatus
  actorDisplayName: string
}

export type LeadClosureRequestedNotificationPayload = {
  requestId: string
  customerDisplayName: string
  vehicleDisplayName: string
  requestedStatus: Extract<LeadStatus, 'CLOSED_WON' | 'CLOSED_LOST'>
  requesterDisplayName: string
  reason: string
}

export type LeadClosureDecidedNotificationPayload = {
  requestId: string
  customerDisplayName: string
  vehicleDisplayName: string
  requestedStatus: Extract<LeadStatus, 'CLOSED_WON' | 'CLOSED_LOST'>
  decision: 'APPROVED' | 'REJECTED'
  reviewerDisplayName: string
  reviewerNote?: string
}

type BaseLeadNotificationResponse<TType extends string, TPayload> = {
  type: TType
  notificationId: string
  leadId: string
  actorUserId: string
  payload: TPayload
  createdAt: string
  readAt?: string | null
  expiresAt?: string | null
}

export type LeadStatusNotificationResponse = BaseLeadNotificationResponse<
  'LEAD_STATUS_CHANGED',
  LeadStatusNotificationPayload
>

export type LeadClosureRequestedNotificationResponse = BaseLeadNotificationResponse<
  'LEAD_CLOSURE_REQUESTED',
  LeadClosureRequestedNotificationPayload
>

export type LeadClosureDecidedNotificationResponse = BaseLeadNotificationResponse<
  'LEAD_CLOSURE_DECIDED',
  LeadClosureDecidedNotificationPayload
>

export type LeadNotificationResponse =
  | LeadStatusNotificationResponse
  | LeadClosureRequestedNotificationResponse
  | LeadClosureDecidedNotificationResponse

export type LegacyLeadNotificationResponse = {
  type: 'LEAD_STATUS_CHANGED'
  notificationId: string
  leadId: string
  actorUserId: string
  payload: LeadStatusNotificationPayload
  createdAt: string
  readAt?: string | null
  expiresAt?: string | null
}

export type NotificationListResponse = {
  items: LeadNotificationResponse[]
  page: number
  limit: number
  totalItems: number
  totalPages: number
  hasMore: boolean
  unreadCount: number
}

export type MarkAllNotificationsReadResponse = {
  markedRead: number
  unreadCount: number
}

export type LeadStatusChangedNotification = LeadStatusNotificationResponse
