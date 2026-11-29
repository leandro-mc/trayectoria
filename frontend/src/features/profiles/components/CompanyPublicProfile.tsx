'use client'

import Link from 'next/link'
import { Briefcase, Building2, MapPin, Pencil, SearchX } from 'lucide-react'
import { Avatar } from '@/components/shared/data/Avatar'
import { EmptyState } from '@/components/shared/feedback/EmptyState'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { JOB_TYPE_LABELS, WORK_MODE_LABELS } from '@/config/constants'
import { ROUTES } from '@/config/routes'
import { useEntityTitle } from '@/lib/navigation/hooks'
import { formatRelativeDate } from '@/lib/utils/date'
import { useAuthStore } from '@/stores/auth.store'
import { useCompanyProfile } from '@/features/company/hooks/useCompany'
import { useCompanyPublicProfile } from '../hooks/useProfiles'
import { ProfileCard, ProfileFact, ProfileHero, ProfileLink, ProfileSkeleton } from './ProfileParts'

/** "Edit" shortcut when a company is looking at its own page. Render for companies only. */
function EditOwnProfile({ companyId }: { companyId: number }) {
  const { data } = useCompanyProfile()
  if (data?.userId !== companyId) return null

  return (
    <Button asChild variant="outline" size="sm">
      <Link href={ROUTES.companyProfile}>
        <Pencil />
        Editar perfil
      </Link>
    </Button>
  )
}

export function CompanyPublicProfile({ companyId }: { companyId: number }) {
  const isCompany = useAuthStore((s) => s.user?.role === 'COMPANY')
  const { data: company, isLoading } = useCompanyPublicProfile(companyId)
  useEntityTitle(`company:${companyId}`, company?.companyName)

  if (isLoading) return <ProfileSkeleton />
  if (!company) {
    return (
      <EmptyState
        icon={SearchX}
        title="No encontramos esta empresa"
        description="Puede que el perfil ya no exista."
        action={{ label: 'Buscar empleos', href: ROUTES.jobs }}
      />
    )
  }

  const name = company.companyName ?? 'Empresa'

  return (
    <div>
      <ProfileHero
        picture={<Avatar name={name} imageUrl={company.logoUrl} size="lg" shape="rounded" />}
        actions={isCompany ? <EditOwnProfile companyId={company.userId} /> : undefined}
      >
        <h1 className="text-2xl font-bold tracking-tight text-foreground">{name}</h1>
        <div className="mt-2 flex flex-wrap items-center gap-x-4 gap-y-1">
          {company.industry && <ProfileFact icon={Building2}>{company.industry}</ProfileFact>}
          {company.location && <ProfileFact icon={MapPin}>{company.location}</ProfileFact>}
          <ProfileLink url={company.website} />
        </div>
      </ProfileHero>

      <div className="mt-4 space-y-4">
        <ProfileCard title="Sobre la empresa">
          {company.about ? (
            <p className="whitespace-pre-line text-sm leading-relaxed text-body">{company.about}</p>
          ) : (
            <p className="text-sm text-muted-foreground">Esta empresa todavía no agregó una descripción.</p>
          )}
        </ProfileCard>

        <ProfileCard title={`Ofertas activas (${company.activeOffers.length})`}>
          {company.activeOffers.length === 0 ? (
            <p className="text-sm text-muted-foreground">No tiene ofertas abiertas en este momento.</p>
          ) : (
            <ul className="grid grid-cols-1 gap-3 md:grid-cols-2">
              {company.activeOffers.map((offer) => (
                <li key={offer.id}>
                  <Link
                    href={ROUTES.publicJob(offer.id)}
                    className="flex h-full flex-col gap-2 rounded-xl border border-border p-4 transition-colors hover:border-brand-border hover:bg-hover"
                  >
                    <span className="flex items-start gap-2">
                      <Briefcase className="mt-0.5 size-4 shrink-0 text-brand-text" aria-hidden="true" />
                      <span className="text-sm font-semibold text-foreground">{offer.title}</span>
                    </span>
                    <span className="flex flex-wrap items-center gap-1.5">
                      {offer.workMode && <Badge variant="brand">{WORK_MODE_LABELS[offer.workMode]}</Badge>}
                      {offer.jobType && <Badge>{JOB_TYPE_LABELS[offer.jobType]}</Badge>}
                    </span>
                    <span className="mt-auto text-xs text-muted-foreground">
                      {[offer.location, formatRelativeDate(offer.createdAt)].filter(Boolean).join(' · ')}
                    </span>
                  </Link>
                </li>
              ))}
            </ul>
          )}
        </ProfileCard>
      </div>
    </div>
  )
}
