import { useQuery } from '@tanstack/react-query'
import { QUERY_KEYS } from '@/config/query-keys'
import { profilesApi } from '../api/profiles.api'

// retry: false — a 403 or 404 is an answer, not a glitch.

export function useCompanyPublicProfile(id: number) {
  return useQuery({
    queryKey: QUERY_KEYS.profiles.company(id),
    queryFn:  () => profilesApi.getCompany(id),
    enabled:  Number.isInteger(id) && id > 0,
    retry:    false,
  })
}

export function useCandidatePublicProfile(id: number) {
  return useQuery({
    queryKey: QUERY_KEYS.profiles.candidate(id),
    queryFn:  () => profilesApi.getCandidate(id),
    enabled:  Number.isInteger(id) && id > 0,
    retry:    false,
  })
}
