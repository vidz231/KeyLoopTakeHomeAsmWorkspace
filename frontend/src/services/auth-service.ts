import { apiRequest, clearCsrfToken } from '@/lib/api-client'
import type {
  CreateStaffUserRequest,
  CurrentUserResponse,
  LoginRequest,
  StaffUserResponse,
} from '@/features/leads/types'

export function login(request: LoginRequest) {
  return apiRequest<CurrentUserResponse>('/api/v1/auth/login', {
    method: 'POST',
    body: request,
  })
}

export async function logout() {
  try {
    await apiRequest<void>('/api/v1/auth/logout', { method: 'POST' })
  } finally {
    clearCsrfToken()
  }
}

export function createStaffUser(request: CreateStaffUserRequest) {
  return apiRequest<StaffUserResponse>('/api/v1/users', {
    method: 'POST',
    body: request,
  })
}
