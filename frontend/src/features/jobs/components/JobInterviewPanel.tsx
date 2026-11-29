// Right panel for AI mode = 'interview'.
// Resumes an existing IN_PROGRESS interview for this job, or auto-starts a new one.

'use client'

import { useEffect, useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { MessageSquare } from 'lucide-react'
import { useInterviews, useStartInterview, useInterview } from '@/features/ai/interviews/hooks/useInterviews'
import { loadFeedback } from '@/features/ai/interviews/utils/feedback-cache'
import { InterviewChat } from '@/features/ai/interviews/components/InterviewChat'
import { useJobsParams } from '../hooks/useJobsParams'
import type { SimulatedInterviewResponse } from '@/features/ai/interviews/types/interviews.types'
import { AIError } from '@/features/ai/components/AIError'
import { useLatestMutation } from '@/features/ai/hooks/useLatestMutation'
import { aiErrorMessage } from '@/features/ai/utils'
import { QUERY_KEYS } from '@/config/query-keys'
import { IconTile } from '@/components/shared/brand/IconTile'
import { SkeletonLines } from '@/components/ui/skeleton'

//  Starting skeleton 

function StartingSkeleton() {
  return (
    <div className="flex flex-col items-center justify-center h-full gap-4 p-6">
      <IconTile icon={MessageSquare} className="size-10 animate-pulse rounded-full" />
      <p className="text-sm text-brand-text font-medium animate-pulse">
        Preparando tu entrevista…
      </p>
      <SkeletonLines count={3} className="w-full max-w-xs" />
    </div>
  )
}

//  Inner chat — loads detail once we have an interviewId 

function InterviewChatLoader({ interviewId }: { interviewId: number }) {
  const { data: interview, isError, refetch } = useInterview(interviewId)

  if (isError) return <AIError message="No se pudo cargar la entrevista." onRetry={() => void refetch()} />
  if (!interview) return <StartingSkeleton />

  return (
    <InterviewChat
      interview={interview}
      initialFeedback={loadFeedback(interviewId)}
      messagesClassName="flex-1 min-h-0"
    />
  )
}

//  Panel 

export function JobInterviewPanel() {
  const { selectedId } = useJobsParams()
  const jobOfferId     = selectedId!

  const queryClient = useQueryClient()
  const list        = useInterviews()
  const { mutate: start } = useStartInterview(jobOfferId)
  const attempt     = useLatestMutation<SimulatedInterviewResponse>(QUERY_KEYS.interviews.start(jobOfferId))

  // The interview found in progress when the panel opened. Kept in state so that finishing it
  // leaves its feedback on screen instead of starting another one.
  const [resumed, setResumed] = useState<{ offerId: number; id: number } | null>(null)
  const resumedId  = resumed?.offerId === jobOfferId ? resumed.id : undefined
  const interviews = list.data
  const inProgress = interviews?.find((iv) => iv.jobOfferId === jobOfferId && iv.status === 'IN_PROGRESS')

  // Adjusted during render (React's pattern for state derived from data): no effect needed.
  if (inProgress && resumedId === undefined) {
    setResumed({ offerId: jobOfferId, id: inProgress.id })
  }

  useEffect(() => {
    if (!interviews || resumedId !== undefined || inProgress) return

    // Read the cache directly: no second request while one is pending (or after a failure,
    // which is retried from the button). A finished interview may be followed by a new one.
    const previous = queryClient.getMutationCache()
      .findAll({ mutationKey: QUERY_KEYS.interviews.start(jobOfferId), exact: true })
      .at(-1)
    const previousId = (previous?.state.data as SimulatedInterviewResponse | undefined)?.id
    const finished   = interviews.some((iv) => iv.id === previousId && iv.status === 'COMPLETED')
    if (!previous || finished) start()
  }, [interviews, resumedId, inProgress, jobOfferId, start, queryClient])

  const activeId = resumedId ?? attempt?.data?.id

  return (
    <div className="flex flex-col h-full bg-card">

      {/* Header */}
      <div className="flex items-center gap-2 px-5 py-3.5 border-b border-border shrink-0">
        <IconTile icon={MessageSquare} size="sm" />
        <span className="text-sm font-semibold text-foreground">
          Entrevista simulada con IA
        </span>
      </div>

      {/* Content */}
      <div className="flex flex-col flex-1 min-h-0">
        {list.isError ? (
          <AIError message="No se pudieron cargar tus entrevistas. Intentá de nuevo." onRetry={() => void list.refetch()} />
        ) : resumedId === undefined && attempt?.status === 'error' ? (
          <AIError message={aiErrorMessage(attempt.error, 'No se pudo iniciar la entrevista.')} onRetry={() => start()} />
        ) : activeId === undefined || attempt?.status === 'pending' ? (
          <StartingSkeleton />
        ) : (
          <InterviewChatLoader interviewId={activeId} />
        )}
      </div>
    </div>
  )
}
