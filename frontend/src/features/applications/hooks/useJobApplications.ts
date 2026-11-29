// Company-side: list and manage applications for a specific offer

import { useQuery, useQueries, useMutation, useQueryClient } from '@tanstack/react-query'
import { applicationsApi } from '../api/applications.api'
import { QUERY_KEYS } from '@/config/query-keys'
import { fetchAllPages } from '@/lib/api/fetch-all-pages'
import type { UpdateApplicationStatusRequest } from '../types/applications.types'

export function useJobApplications(offerId: number, page = 0) {
  return useQuery({
    queryKey: [...QUERY_KEYS.applications.forOffer(offerId), page],
    queryFn:  () => applicationsApi.getForOffer(offerId, { page, size: 20 }),
    enabled:  !!offerId,
  })
}

/** Every application received by each of the given offers, for the company dashboard. */
export function useApplicationsForOffers(offerIds: readonly number[]) {
  return useQueries({
    queries: offerIds.map((offerId) => ({
      queryKey: [...QUERY_KEYS.applications.forOffer(offerId), 'all'],
      queryFn:  () => fetchAllPages((params) => applicationsApi.getForOffer(offerId, params)),
    })),
    combine: (results) => ({
      applications: results.flatMap((r) => r.data ?? []),
      isLoading:    results.some((r) => r.isLoading),
      isError:      results.some((r) => r.isError),
    }),
  })
}

// Fetches page size=1 just to get totalElements — cheap and cached per offer.
export function useOfferApplicationCount(offerId: number) {
  return useQuery({
    queryKey: [...QUERY_KEYS.applications.forOffer(offerId), 'count'],
    queryFn:  () => applicationsApi.getForOffer(offerId, { page: 0, size: 1 }),
    enabled:  !!offerId,
    staleTime: 1000 * 60 * 2,
  })
}

export function useUpdateApplicationStatus() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({
      id,
      data,
    }: {
      id:   number
      data: UpdateApplicationStatusRequest
    }) => applicationsApi.updateStatus(id, data),
    onSuccess: (updated) => {
      void queryClient.invalidateQueries({ queryKey: QUERY_KEYS.company.stats })
      // Invalidate the specific offer's applications list
      void queryClient.invalidateQueries({
        queryKey: QUERY_KEYS.applications.forOffer(updated.jobOfferId),
      })
    },
  })
}
