import type { Metadata } from 'next'
import { CompanyPublicProfile } from '@/features/profiles/components/CompanyPublicProfile'

export const metadata: Metadata = { title: 'Perfil de empresa' }

export default async function CompanyProfilePage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params
  return <CompanyPublicProfile companyId={Number(id)} />
}
