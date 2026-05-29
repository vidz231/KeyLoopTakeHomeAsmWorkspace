import { apiRequest } from '@/lib/api-client'
import type {
  CurrentUserResponse,
  ReferenceDataResponse,
} from '@/features/leads/types'

export function fetchCurrentUser(tokenUserId: string) {
  return apiRequest<CurrentUserResponse>('/api/v1/me', { tokenUserId })
}

export function fetchReferenceData(tokenUserId: string) {
  return apiRequest<ReferenceDataResponse>('/api/v1/reference-data', { tokenUserId })
}
