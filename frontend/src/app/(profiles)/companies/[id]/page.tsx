import { CompanyPublicProfile } from '@/features/profiles/components/CompanyPublicProfile'

export default async function CompanyProfilePage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params
  return <CompanyPublicProfile companyId={Number(id)} />
}
