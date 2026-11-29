import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { curriculaApi } from '../api/curricula.api'
import { QUERY_KEYS } from '@/config/query-keys'

export function useCurricula(enabled = true) {
  return useQuery({
    queryKey: QUERY_KEYS.curricula.all,
    queryFn:  curriculaApi.getAll,
    enabled,
    staleTime: 1000 * 60 * 5,
  })
}

export function useCurriculum(id: number | null) {
  return useQuery({
    queryKey: QUERY_KEYS.curricula.detail(id ?? 0),
    queryFn:  () => curriculaApi.getById(id!),
    enabled:  id !== null,
    staleTime: 1000 * 60 * 10,
  })
}

// Returns the latest AI-generated curriculum for the current candidate + offer.
// 404 from the server becomes status:'error' with a falsy `data`.
// retry:false so a 404 resolves immediately — callers use isError to decide.
export function useLatestCurriculum(
  candidateId: number | null | undefined,
  offerId:     number | null,
) {
  return useQuery({
    queryKey: QUERY_KEYS.curricula.latest(candidateId ?? 0, offerId ?? 0),
    queryFn:  () => curriculaApi.getLatest(candidateId!, offerId!),
    enabled:  candidateId != null && offerId != null,
    staleTime: 1000 * 60 * 5,
    retry:    false,   // treat 404 as "not found", don't retry
  })
}

// Builds a virtual curriculum from the candidate's profile.
// id:0 / isAiGenerated:false — not stored in DB.
// Company-only: shown when candidate did not attach a CV to their application.
export function useBaseCurriculum(candidateId: number | null | undefined) {
  return useQuery({
    queryKey: QUERY_KEYS.curricula.base(candidateId ?? 0),
    queryFn:  () => curriculaApi.getBase(candidateId!),
    enabled:  candidateId != null,
    staleTime: 1000 * 60 * 10,
  })
}

/**
 * Keyed by offer: callers read progress and failures with useLatestMutation, which keeps
 * working if the panel that started the generation is closed before it finishes.
 */
export function useGenerateCurriculum(offerId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationKey: QUERY_KEYS.curricula.generate(offerId),
    mutationFn: () => curriculaApi.generate({ jobOfferId: offerId }),
    onSuccess: (cv) => {
      // Populate the detail cache immediately so subsequent fetches don't re-request
      queryClient.setQueryData(QUERY_KEYS.curricula.detail(cv.id), cv)
      // Show it right away wherever "latest CV for this offer" is being watched
      queryClient.setQueriesData(
        { predicate: (q) => q.queryKey[0] === 'curricula' && q.queryKey[1] === 'latest' && q.queryKey[3] === offerId },
        cv,
      )
      void queryClient.invalidateQueries({ queryKey: QUERY_KEYS.curricula.all })
    },
  })
}

export function useDeleteCurriculum() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => curriculaApi.delete(id),
    onSuccess: () => {
      // Forget past generations, so opening that offer again creates a new CV.
      const mutations = queryClient.getMutationCache()
      mutations.findAll({ mutationKey: ['curricula', 'generate'] }).forEach((m) => mutations.remove(m))
      void queryClient.invalidateQueries({ queryKey: QUERY_KEYS.curricula.all })
    },
  })
}
