'use client'

import Link from 'next/link'
import { CheckCircle2, Clock, ListChecks, PlusCircle, Users } from 'lucide-react'
import { BarList } from '@/components/shared/charts/BarList'
import { ChartCard } from '@/components/shared/charts/ChartCard'
import { ColumnChart } from '@/components/shared/charts/ColumnChart'
import { StatTile } from '@/components/shared/charts/StatTile'
import { PageHeader } from '@/components/shared/layout/PageHeader'
import { Button } from '@/components/ui/button'
import { ErrorAlert } from '@/components/ui/error-alert'
import { ROUTES } from '@/config/routes'
import { useApplicationsForOffers } from '@/features/applications/hooks/useJobApplications'
import { useCompanyStats } from '@/features/company/hooks/useCompany'
import { countByStatus, countByWeek, percent, plural } from '@/features/dashboard/stats'
import { useAllMyJobOffers } from '@/features/jobs/hooks/useJobOffers'

const TOP_OFFERS = 6

export default function CompanyDashboardPage() {
  const stats  = useCompanyStats()
  const offers = useAllMyJobOffers()
  const { applications, isLoading, isError } = useApplicationsForOffers((offers.data ?? []).map((o) => o.id))

  const loading  = offers.isLoading || isLoading
  const total    = applications.length
  const accepted = applications.filter((a) => a.status === 'ACCEPTED').length

  const byStatus = countByStatus(applications)
  const byWeek   = countByWeek(applications)
  const byOffer  = (offers.data ?? [])
    .map((offer) => {
      const value = applications.filter((a) => a.jobOfferId === offer.id).length
      return {
        key: String(offer.id),
        label: offer.title,
        value,
        href: ROUTES.offerApplications(offer.id),
        tooltip: `${offer.title}: ${plural(value, 'postulación', 'postulaciones')}`,
      }
    })
    .sort((a, b) => b.value - a.value)
    .slice(0, TOP_OFFERS)

  return (
    <div>
      <PageHeader
        title="Inicio"
        description={
          stats.data && offers.data
            ? `Recibiste ${plural(stats.data.totalApplications, 'postulación', 'postulaciones')} en ${plural(offers.data.length, 'oferta publicada', 'ofertas publicadas')}.`
            : 'Resumen de tu actividad'
        }
        className="mb-6"
        actions={
          <Button asChild>
            <Link href={ROUTES.newOffer}>
              <PlusCircle />
              Nueva oferta
            </Link>
          </Button>
        }
      />

      {(stats.isError || offers.isError || isError) && (
        <ErrorAlert className="mb-4">Algunos datos no se pudieron cargar. Recargá la página para reintentar.</ErrorAlert>
      )}

      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <StatTile
          icon={ListChecks} tone="success" label="Ofertas activas" href={ROUTES.offers}
          value={stats.data?.activeOffers}
          hint={offers.data ? `de ${offers.data.length} en total` : undefined}
        />
        <StatTile
          icon={Users} tone="brand" label="Total postulaciones" href={ROUTES.offers}
          value={stats.data?.totalApplications}
          hint="recibidas"
        />
        <StatTile
          icon={Clock} tone="warning" label="Sin revisar" href={ROUTES.offers}
          value={stats.data?.pendingApplications}
          hint="esperan tu respuesta"
        />
        <StatTile
          icon={CheckCircle2} label="Aceptadas" href={ROUTES.offers}
          value={loading ? undefined : accepted}
          hint={`${percent(accepted, total)}% de las recibidas`}
        />
      </div>

      <div className="mt-4 grid grid-cols-1 gap-4 lg:grid-cols-2">
        <ChartCard
          title="Postulaciones por estado"
          description="Cómo va la selección en todas tus ofertas"
          loading={loading}
          isEmpty={total === 0}
          emptyText="Todavía no recibiste postulaciones."
          table={{ head: ['Estado', 'Postulaciones'], rows: byStatus.map((s) => [s.label, s.value]) }}
        >
          <BarList items={byStatus} />
        </ChartCard>

        <ChartCard
          title="Postulaciones recibidas"
          description="Por semana, en las últimas 8 semanas"
          loading={loading}
          isEmpty={byWeek.every((w) => w.value === 0)}
          emptyText="No recibiste postulaciones en las últimas 8 semanas."
          table={{ head: ['Semana', 'Postulaciones'], rows: byWeek.map((w) => [w.label, w.value]) }}
        >
          <ColumnChart items={byWeek} />
        </ChartCard>

        <ChartCard
          title="Ofertas con más postulantes"
          description="Tocá una barra para ver sus postulantes"
          loading={loading}
          isEmpty={byOffer.length === 0}
          emptyText="Publicá una oferta para empezar a recibir postulaciones."
          table={{ head: ['Oferta', 'Postulaciones'], rows: byOffer.map((o) => [o.label, o.value]) }}
          className="lg:col-span-2"
        >
          <BarList items={byOffer} />
        </ChartCard>
      </div>
    </div>
  )
}
