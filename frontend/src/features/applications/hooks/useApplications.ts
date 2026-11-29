import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { applicationsApi } from '../api/applications.api'
import { QUERY_KEYS } from '@/config/query-keys'
import { fetchAllPages } from '@/lib/api/fetch-all-pages'
import type { ApplyRequest } from '../types/applications.types'

/** Every application of the signed-in candidate, newest first. */
export function useAllMyApplications(enabled = true) {
  return useQuery({
    queryKey: [...QUERY_KEYS.applications.mine, 'all'],
    queryFn:  () => fetchAllPages(applicationsApi.getMine),
    enabled,
  })
}

export function useApply() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ jobOfferId, data }: { jobOfferId: number; data?: ApplyRequest }) =>
      applicationsApi.apply(jobOfferId, data),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: QUERY_KEYS.applications.mine })
    },
  })
}

export function useWithdrawApplication() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => applicationsApi.delete(id),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: QUERY_KEYS.applications.mine })
    },
  })
}

// Checks whether the current candidate has already applied to a given offer.
// Cache is invalidated by useApply onSuccess so this stays accurate.
export function useHasApplied(jobOfferId: number | null) {
  const { data } = useAllMyApplications(jobOfferId !== null)

  const application = data?.find((a) => a.jobOfferId === jobOfferId) ?? null

  return {
    hasApplied:  application !== null,
    application,
  }
}
