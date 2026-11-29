'use client'

import Link from 'next/link'
import { Bookmark, Briefcase, CheckCircle2, FileText, Hourglass, MessageSquare, Search } from 'lucide-react'
import { BarList } from '@/components/shared/charts/BarList'
import { ChartCard } from '@/components/shared/charts/ChartCard'
import { ColumnChart } from '@/components/shared/charts/ColumnChart'
import { StatTile } from '@/components/shared/charts/StatTile'
import { PageHeader } from '@/components/shared/layout/PageHeader'
import { Button } from '@/components/ui/button'
import { ErrorAlert } from '@/components/ui/error-alert'
import { ROUTES } from '@/config/routes'
import { useCurricula } from '@/features/ai/curricula/hooks/useCurricula'
import { useInterviews } from '@/features/ai/interviews/hooks/useInterviews'
import { useAllMyApplications } from '@/features/applications/hooks/useApplications'
import { useCandidateProfile, useCandidateSkills } from '@/features/candidate/hooks/useCandidate'
import { countByStatus, countByWeek, percent, plural, topSkills } from '@/features/dashboard/stats'
import { useAllActiveJobOffers } from '@/features/jobs/hooks/useJobOffers'
import { useAllSavedOffers } from '@/features/saved-offers/hooks/useSavedOffers'

export default function DashboardPage() {
  const profile      = useCandidateProfile()
  const skills       = useCandidateSkills()
  const applications = useAllMyApplications()
  const saved        = useAllSavedOffers()
  const curricula    = useCurricula()
  const interviews   = useInterviews()
  const market       = useAllActiveJobOffers()

  const apps       = applications.data ?? []
  const total      = apps.length
  const accepted   = apps.filter((a) => a.status === 'ACCEPTED').length
  const inProgress = apps.filter((a) => ['PENDING', 'VIEWED', 'IN_REVIEW'].includes(a.status)).length
  const reviewed   = apps.filter((a) => a.status !== 'PENDING').length
  const completed  = interviews.data?.filter((i) => i.status === 'COMPLETED').length ?? 0

  const byStatus = countByStatus(apps)
  const byWeek   = countByWeek(apps)
  const demanded = topSkills(market.data ?? [], new Set((skills.data ?? []).map((s) => s.id)))
  const owned    = demanded.filter((s) => s.checked).length

  const failed = [applications, saved, curricula, interviews, market, skills].some((q) => q.isError)
  const firstName = profile.data?.firstName

  return (
    <div>
      <PageHeader
        title={firstName ? `Hola, ${firstName}` : 'Inicio'}
        description={
          !applications.data
            ? 'Resumen de tu búsqueda laboral'
            : total === 0
              ? 'Todavía no te postulaste a ninguna oferta.'
              : `Hiciste ${plural(total, 'postulación', 'postulaciones')}: las empresas ya revisaron ${reviewed} (${percent(reviewed, total)}%).`
        }
        className="mb-6"
        actions={
          <Button asChild>
            <Link href={ROUTES.jobs}>
              <Search />
              <span className="hidden sm:inline">Buscar empleos</span>
              <span className="sm:hidden">Buscar</span>
            </Link>
          </Button>
        }
      />

      {failed && <ErrorAlert className="mb-4">Algunos datos no se pudieron cargar. Recargá la página para reintentar.</ErrorAlert>}

      <div className="grid grid-cols-2 gap-3 md:grid-cols-3">
        <StatTile
          icon={Briefcase} tone="brand" label="Postulaciones" href={ROUTES.applications}
          value={applications.data?.length}
          hint="enviadas en total"
        />
        <StatTile
          icon={Hourglass} tone="warning" label="En proceso" href={ROUTES.applications}
          value={applications.data && inProgress}
          hint="sin respuesta final"
        />
        <StatTile
          icon={CheckCircle2} tone="success" label="Aceptadas" href={ROUTES.applications}
          value={applications.data && accepted}
          hint={`${percent(accepted, total)}% de tus postulaciones`}
        />
        <StatTile
          icon={Bookmark} label="Ofertas guardadas" href={ROUTES.saved}
          value={saved.data?.length}
          hint="para revisar luego"
        />
        <StatTile
          icon={FileText} label="Currículums con IA" href={ROUTES.curricula}
          value={curricula.data?.length}
          hint="adaptados a ofertas"
        />
        <StatTile
          icon={MessageSquare} label="Entrevistas simuladas" href={ROUTES.interviews}
          value={interviews.data?.length}
          hint={plural(completed, 'completada', 'completadas')}
        />
      </div>

      <div className="mt-4 grid grid-cols-1 gap-4 lg:grid-cols-2">
        <ChartCard
          title="Postulaciones por estado"
          description="En qué punto está cada una"
          loading={applications.isLoading}
          isEmpty={total === 0}
          emptyText="Cuando te postules vas a ver acá el estado de cada proceso."
          table={{ head: ['Estado', 'Postulaciones'], rows: byStatus.map((s) => [s.label, s.value]) }}
        >
          <BarList items={byStatus} />
        </ChartCard>

        <ChartCard
          title="Actividad semanal"
          description="Postulaciones enviadas en las últimas 8 semanas"
          loading={applications.isLoading}
          isEmpty={byWeek.every((w) => w.value === 0)}
          emptyText="No enviaste postulaciones en las últimas 8 semanas."
          table={{ head: ['Semana', 'Postulaciones'], rows: byWeek.map((w) => [w.label, w.value]) }}
        >
          <ColumnChart items={byWeek} />
        </ChartCard>

        <ChartCard
          title="Habilidades más pedidas"
          description={
            demanded.length > 0
              ? `En las ofertas activas. Tenés ${owned} de las ${demanded.length} (marcadas con ✓ y en color).`
              : 'En las ofertas activas'
          }
          loading={market.isLoading || skills.isLoading}
          isEmpty={demanded.length === 0}
          emptyText="No hay ofertas activas con habilidades indicadas."
          table={{
            head: ['Habilidad', 'Ofertas'],
            rows: demanded.map((s) => [`${s.label}${s.checked ? ' (en tu perfil)' : ''}`, s.value]),
          }}
          className="lg:col-span-2"
        >
          <BarList items={demanded} />
        </ChartCard>
      </div>
    </div>
  )
}
