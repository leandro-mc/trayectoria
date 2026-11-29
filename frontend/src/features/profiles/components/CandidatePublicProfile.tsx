'use client'

import { GraduationCap, Mail, MapPin, SearchX } from 'lucide-react'
import { Avatar } from '@/components/shared/data/Avatar'
import { EmptyState } from '@/components/shared/feedback/EmptyState'
import { Badge } from '@/components/ui/badge'
import { LANGUAGE_LEVEL_LABELS } from '@/config/constants'
import { ROUTES } from '@/config/routes'
import { formatDate, formatPeriod } from '@/lib/utils/date'
import { useCandidatePublicProfile } from '../hooks/useProfiles'
import { ProfileBack, ProfileCard, ProfileFact, ProfileHero, ProfileLink, ProfileSkeleton } from './ProfileParts'

const NONE = <p className="text-sm text-muted-foreground">Sin información cargada.</p>

/** Most recent first; entries without a date go last. */
const byStartDesc = <T extends { startDate: string | null }>(items: readonly T[]) =>
  [...items].sort((a, b) => (b.startDate ?? '').localeCompare(a.startDate ?? ''))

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

  const name       = [candidate.firstName, candidate.lastName].filter(Boolean).join(' ') || candidate.email
  const experience = byStartDesc(candidate.workExperiences)
  const education  = byStartDesc(candidate.educations)
  const current    = experience.find((e) => e.isCurrent)
  const headline   = current && [current.position, current.company].filter(Boolean).join(' en ')
  const hasLinks   = candidate.linkedinUrl || candidate.githubUrl || candidate.portfolioUrl

  return (
    <div>
      <ProfileBack />

      <ProfileHero picture={<Avatar name={name} imageUrl={candidate.profileImageUrl} size="lg" shape="rounded" />}>
        <h1 className="text-2xl font-bold tracking-tight text-foreground">{name}</h1>
        {headline && <p className="mt-0.5 text-sm font-medium text-body">{headline}</p>}
        <div className="mt-2 flex flex-wrap items-center gap-x-4 gap-y-1">
          {candidate.location && <ProfileFact icon={MapPin}>{candidate.location}</ProfileFact>}
          <ProfileFact icon={Mail}>
            <a href={`mailto:${candidate.email}`} className="truncate hover:text-brand-text hover:underline">{candidate.email}</a>
          </ProfileFact>
        </div>
        {hasLinks && (
          <div className="mt-2 flex flex-wrap gap-x-4 gap-y-1">
            <ProfileLink url={candidate.linkedinUrl} label="LinkedIn" />
            <ProfileLink url={candidate.githubUrl} label="GitHub" />
            <ProfileLink url={candidate.portfolioUrl} label="Portafolio" />
          </div>
        )}
      </ProfileHero>

      <div className="mt-4 grid grid-cols-1 items-start gap-4 lg:grid-cols-3">
        <div className="space-y-4 lg:col-span-2">
          <ProfileCard title="Sobre mí">
            {candidate.bio ? <p className="whitespace-pre-line text-sm leading-relaxed text-body">{candidate.bio}</p> : NONE}
          </ProfileCard>

          <ProfileCard title="Experiencia">
            {experience.length === 0 ? NONE : (
              <ol className="space-y-5 border-l border-border pl-4">
                {experience.map((job) => (
                  <li key={job.id} className="relative">
                    <span aria-hidden="true" className="absolute -left-[21px] top-1.5 size-2.5 rounded-full border-2 border-card bg-primary" />
                    <p className="text-sm font-semibold text-foreground">{job.position}</p>
                    <p className="text-sm text-body">{job.company}</p>
                    <p className="text-xs text-muted-foreground">{formatPeriod(job.startDate, job.endDate, job.isCurrent)}</p>
                    {job.description && <p className="mt-1.5 whitespace-pre-line text-sm leading-relaxed text-body">{job.description}</p>}
                  </li>
                ))}
              </ol>
            )}
          </ProfileCard>

          <ProfileCard title="Educación">
            {education.length === 0 ? NONE : (
              <ul className="space-y-4">
                {education.map((study) => (
                  <li key={study.id} className="flex gap-3">
                    <span aria-hidden="true" className="flex size-9 shrink-0 items-center justify-center rounded-lg bg-muted">
                      <GraduationCap className="size-4 text-muted-foreground" />
                    </span>
                    <div className="min-w-0">
                      <p className="text-sm font-semibold text-foreground">{study.institution}</p>
                      <p className="text-sm text-body">{[...new Set([study.degree, study.fieldOfStudy].filter(Boolean))].join(' · ')}</p>
                      {study.startDate && (
                        <p className="text-xs text-muted-foreground">
                          {formatDate(study.startDate, 'MMM yyyy')} – {study.endDate ? formatDate(study.endDate, 'MMM yyyy') : 'Actual'}
                        </p>
                      )}
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </ProfileCard>
        </div>

        <div className="space-y-4">
          <ProfileCard title="Habilidades">
            {candidate.skills.length === 0 ? NONE : (
              <ul className="flex flex-wrap gap-1.5">
                {candidate.skills.map((skill) => <li key={skill.id}><Badge variant="brand">{skill.name}</Badge></li>)}
              </ul>
            )}
          </ProfileCard>

          <ProfileCard title="Idiomas">
            {candidate.languages.length === 0 ? NONE : (
              <dl className="space-y-2">
                {candidate.languages.map(({ language, level }) => (
                  <div key={language} className="flex items-baseline justify-between gap-3 text-sm">
                    <dt className="font-medium text-foreground">{language}</dt>
                    <dd className="text-right text-muted-foreground">{level ? LANGUAGE_LEVEL_LABELS[level] : '—'}</dd>
                  </div>
                ))}
              </dl>
            )}
          </ProfileCard>
        </div>
      </div>
    </div>
  )
}
