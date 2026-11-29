'use client'

import { ErrorAlert } from '@/components/ui/error-alert'
import { ROUTES } from '@/config/routes'
import { useCandidateProfile } from '@/features/candidate/hooks/useCandidate'
import { CandidateProfileView } from './CandidateProfileView'
import { EditProfileButton, ProfileSkeleton } from './ProfileParts'

/** "Mi perfil": the candidate's own profile as others read it, with the way into the form. */
export function OwnCandidateProfile() {
  const { data: candidate, isLoading } = useCandidateProfile()

  if (isLoading) return <ProfileSkeleton />
  if (!candidate) return <ErrorAlert>No se pudo cargar tu perfil. Recargá la página para reintentar.</ErrorAlert>

  return <CandidateProfileView candidate={candidate} actions={<EditProfileButton href={ROUTES.editProfile} />} />
}
