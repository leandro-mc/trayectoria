import { CandidatePublicProfile } from '@/features/profiles/components/CandidatePublicProfile'

export default async function CandidateProfilePage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params
  return <CandidatePublicProfile candidateId={Number(id)} />
}
