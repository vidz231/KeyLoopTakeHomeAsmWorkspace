import { apiRequest } from '@/lib/api-client'
import type {
  CurrentUserResponse,
  ReferenceDataResponse,
} from '@/features/leads/types'

export function fetchCurrentUser() {
  return apiRequest<CurrentUserResponse>('/api/v1/me')
}

export function fetchReferenceData() {
  return apiRequest<ReferenceDataResponse>('/api/v1/reference-data')
}
