import type { Metadata } from 'next'
import { CandidatePublicProfile } from '@/features/profiles/components/CandidatePublicProfile'

export const metadata: Metadata = { title: 'Perfil del candidato' }

export default async function CandidateProfilePage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params
  return <CandidatePublicProfile candidateId={Number(id)} />
}
