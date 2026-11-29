import { apiClient } from '@/lib/api/client'
import type { CandidatePublicProfileResponse, CompanyPublicProfileResponse } from '../types/profiles.types'

export const profilesApi = {
  getCompany: (id: number) =>
    apiClient.get<CompanyPublicProfileResponse>(`/companies/${id}`).then((r) => r.data),

  // Company role only, and only for candidates who applied to one of its offers.
  getCandidate: (id: number) =>
    apiClient.get<CandidatePublicProfileResponse>(`/candidates/${id}`).then((r) => r.data),
}
