'use client'

import { SearchX } from 'lucide-react'
import { EmptyState } from '@/components/shared/feedback/EmptyState'
import { ROUTES } from '@/config/routes'
import { useCandidatePublicProfile } from '../hooks/useProfiles'
import { CandidateProfileView } from './CandidateProfileView'
import { ProfileSkeleton } from './ProfileParts'

export function CandidatePublicProfile({ candidateId }: { candidateId: number }) {
  const { data: candidate, isLoading } = useCandidatePublicProfile(candidateId)

  if (isLoading) return <ProfileSkeleton />
  if (!candidate) {
    return (
      <EmptyState
        icon={SearchX}
        title="Perfil no disponible"
        description="Solo podés ver a quienes se postularon a alguna de tus ofertas."
        action={{ label: 'Mis ofertas', href: ROUTES.offers }}
      />
    )
  }

  return <CandidateProfileView candidate={candidate} />
}
