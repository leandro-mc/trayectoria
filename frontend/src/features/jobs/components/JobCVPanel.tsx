// Right panel for AI mode = 'cv'.
// Shows the latest CV for the selected job, generating one if there is none yet.

'use client'

import { useEffect } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { AxiosError } from 'axios'
import { RefreshCw, FileText } from 'lucide-react'
import { useCandidateProfile } from '@/features/candidate/hooks/useCandidate'
import { useLatestCurriculum, useGenerateCurriculum } from '@/features/ai/curricula/hooks/useCurricula'
import { CurriculumDisplay } from '@/features/ai/curricula/components/CurriculumDisplay'
import type { GeneratedCurriculumResponse } from '@/features/ai/curricula/types/curricula.types'
import { AIError } from '@/features/ai/components/AIError'
import { useLatestMutation } from '@/features/ai/hooks/useLatestMutation'
import { aiErrorMessage } from '@/features/ai/utils'
import { useJobsParams } from '../hooks/useJobsParams'
import { QUERY_KEYS } from '@/config/query-keys'
import { Skeleton, SkeletonLines } from '@/components/ui/skeleton'
import { IconTile } from '@/components/shared/brand/IconTile'
import { SimulatedAiNote } from '@/components/shared/feedback/SimulatedAiNote'
import { ErrorAlert } from '@/components/ui/error-alert'
import { Button } from '@/components/ui/button'

//  Loading skeleton

function GeneratingSkeleton({ label }: { label: string }) {
  return (
    <div role="status" className="p-5">
      <div className="flex items-center gap-2 mb-5">
        <IconTile icon={FileText} size="sm" className="animate-pulse rounded-full" />
        <span className="text-sm font-medium text-brand-text animate-pulse">
          {label}
        </span>
      </div>
      <SkeletonLines count={6} />
      <div className="mt-6 space-y-2.5">
        <Skeleton className="h-2 rounded w-1/4" />
        <SkeletonLines count={3} className="space-y-2.5" />
      </div>
    </div>
  )
}

//  Panel

export function JobCVPanel() {
  const { selectedId } = useJobsParams()
  const jobOfferId     = selectedId!   // Parent ensures selectedId is non-null in AI mode

  const queryClient = useQueryClient()

  // Candidate userId is needed for the /curricula/latest endpoint.
  // Profile is cached after first visit — this rarely makes a network request.
  const profile     = useCandidateProfile()
  const candidateId = profile.data?.userId ?? null

  const latest   = useLatestCurriculum(candidateId, jobOfferId)
  const notFound = latest.error instanceof AxiosError && latest.error.response?.status === 404

  const { mutate: generate } = useGenerateCurriculum(jobOfferId)
  const attempt    = useLatestMutation<GeneratedCurriculumResponse>(QUERY_KEYS.curricula.generate(jobOfferId))
  const generating = attempt?.status === 'pending'

  //  Auto-generate when no CV exists
  useEffect(() => {
    if (!notFound) return
    // Read the cache directly: one attempt per offer, even across StrictMode's double effect
    // or a reopened panel. A failed one is retried only from the button.
    const attempted = queryClient.getMutationCache()
      .find({ mutationKey: QUERY_KEYS.curricula.generate(jobOfferId), exact: true })
    if (!attempted) generate()
  }, [notFound, jobOfferId, generate, queryClient])

  //  Derived state
  const cv        = latest.data ?? attempt?.data
  const loadError = profile.error ?? (notFound ? null : latest.error)
  const failure =
    attempt?.status === 'error'
      ? aiErrorMessage(attempt.error, 'No se pudo generar el currículum. Verificá que tu perfil esté completo.')
      : loadError
        ? 'No se pudo cargar tu currículum. Intentá de nuevo.'
        : null

  function retry() {
    if (profile.error)  void profile.refetch()
    else if (loadError) void latest.refetch()
    else                generate()
  }

  return (
    <div className="flex flex-col h-full bg-card">

      {/* Header */}
      <div className="flex items-center justify-between px-5 py-3.5 border-b border-border shrink-0">
        <div className="flex items-center gap-2">
          <IconTile icon={FileText} size="sm" />
          <span className="text-sm font-semibold text-foreground">
            CV personalizado con IA
          </span>
        </div>

        {cv && !generating && (
          <Button
            variant="outline"
            size="sm"
            onClick={() => generate()}
            className="text-muted-foreground hover:text-foreground"
          >
            <RefreshCw className="w-3 h-3" />
            Regenerar
          </Button>
        )}
      </div>

      {/* Content */}
      <div className="flex-1 min-h-0 overflow-y-auto">
        {generating ? (
          <GeneratingSkeleton label="Generando tu currículum personalizado…" />
        ) : cv ? (
          <div className="px-5 py-4">
            {/* A failed regeneration keeps the previous CV on screen. */}
            {failure && <ErrorAlert className="mb-3">{failure}</ErrorAlert>}
            <SimulatedAiNote kind="cv" className="mb-3" />
            <CurriculumDisplay content={cv.content} compact />
          </div>
        ) : failure ? (
          <AIError message={failure} onRetry={retry} />
        ) : (
          <GeneratingSkeleton label="Buscando currículum existente…" />
        )}
      </div>
    </div>
  )
}
