'use client'

import { ErrorAlert } from '@/components/ui/error-alert'
import { useCompanyProfile } from '@/features/company/hooks/useCompany'
import { CompanyPublicProfile } from './CompanyPublicProfile'
import { ProfileSkeleton } from './ProfileParts'

/** "Mi empresa": the public profile of the signed-in company (it shows "Editar" to its owner). */
export function OwnCompanyProfile() {
  const { data: company, isLoading } = useCompanyProfile()

  if (isLoading) return <ProfileSkeleton />
  if (!company) return <ErrorAlert>No se pudo cargar tu perfil. Recargá la página para reintentar.</ErrorAlert>

  return <CompanyPublicProfile companyId={company.userId} />
}
