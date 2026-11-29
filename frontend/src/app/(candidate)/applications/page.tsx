'use client'

import { Suspense } from 'react'
import Link from 'next/link'
import { Briefcase, ExternalLink, SearchX, Trash2 } from 'lucide-react'
import { FilterChip, FilterChipRow } from '@/components/shared/data/FilterChip'
import { Pagination } from '@/components/shared/data/Pagination'
import { ApplicationStatusBadge } from '@/components/shared/data/StatusBadge'
import { EmptyState } from '@/components/shared/feedback/EmptyState'
import { CardSkeleton } from '@/components/shared/feedback/PageSkeleton'
import { SearchInput } from '@/components/shared/forms/SearchInput'
import { PageHeader } from '@/components/shared/layout/PageHeader'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { ErrorAlert } from '@/components/ui/error-alert'
import { useAllMyApplications, useWithdrawApplication } from '@/features/applications/hooks/useApplications'
import { ROUTES } from '@/config/routes'
import { useQueryState } from '@/lib/navigation/hooks'
import { formatDate } from '@/lib/utils/date'
import { matchesQuery, paginateLocal } from '@/lib/utils/search'
import type { ApplicationStatus } from '@/types/global.types'

type Tab = ApplicationStatus | 'ALL'

const PAGE_SIZE = 10

const STATUS_TABS: { label: string; value: Tab }[] = [
  { label: 'Todas',       value: 'ALL'       },
  { label: 'Pendientes',  value: 'PENDING'   },
  { label: 'Vistas',      value: 'VIEWED'    },
  { label: 'En revisión', value: 'IN_REVIEW' },
  { label: 'Aceptadas',   value: 'ACCEPTED'  },
  { label: 'Rechazadas',  value: 'REJECTED'  },
]

function Applications() {
  const [params, setParams] = useQueryState()
  const page      = Number(params.get('page') ?? 0) || 0
  const query     = params.get('q') ?? ''
  const activeTab = STATUS_TABS.find((t) => t.value === params.get('status'))?.value ?? 'ALL'

  const { data: applications, isLoading, isError } = useAllMyApplications()
  const { mutate: withdraw, isPending: withdrawing } = useWithdrawApplication()

  // The search narrows the list first, so each tab's count matches what it will show.
  const found  = (applications ?? []).filter((a) => matchesQuery(query, [a.jobOfferTitle, a.companyName]))
  const shown  = found.filter((a) => activeTab === 'ALL' || a.status === activeTab)
  const view   = paginateLocal(shown, page, PAGE_SIZE)
  const total  = applications?.length ?? 0

  const search       = (value: string) => setParams({ q: value, page: null })
  const clearFilters = () => setParams({ q: null, status: null, page: null })

  return (
    <div>
      <PageHeader title="Mis Postulaciones" description="Seguí el estado de tus aplicaciones" className="mb-5" />

      <SearchInput
        value={query}
        onChange={search}
        placeholder="Buscar por puesto o empresa..."
        label="Buscar en tus postulaciones"
        className="mb-3"
      />

      <div className="mb-2">
        <FilterChipRow label="Filtrar por estado">
          {STATUS_TABS.map((tab) => (
            <FilterChip key={tab.value} active={activeTab === tab.value} onClick={() => setParams({ status: tab.value === 'ALL' ? null : tab.value, page: null })}>
              {tab.label}
              {applications && ` (${tab.value === 'ALL' ? found.length : found.filter((a) => a.status === tab.value).length})`}
            </FilterChip>
          ))}
        </FilterChipRow>
      </div>

      {/* Loading */}
      {isLoading && (
        <div className="space-y-3">
          {Array.from({ length: 4 }).map((_, i) => <CardSkeleton key={i} />)}
        </div>
      )}

      {isError && <ErrorAlert>No se pudieron cargar tus postulaciones.</ErrorAlert>}

      {/* Empty: nothing yet vs. nothing that matches */}
      {applications && total === 0 && (
        <EmptyState
          icon={Briefcase}
          title="No hay postulaciones"
          description="Explorá el catálogo de ofertas y postulate a las que más te interesen."
          action={{ label: 'Buscar empleos', href: ROUTES.jobs }}
        />
      )}
      {total > 0 && shown.length === 0 && (
        <EmptyState
          icon={SearchX}
          title="Sin resultados"
          description="Ninguna postulación coincide con la búsqueda o el estado elegido."
          action={{ label: 'Limpiar filtros', onClick: clearFilters }}
        />
      )}

      {/* List */}
      {view.content.length > 0 && (
        <div className="space-y-3">
          {view.content.map((app) => (
            <Card padding="md" key={app.id} className="flex items-start gap-4">
              <div className="flex-1 min-w-0">
                <div className="flex items-start justify-between gap-3 mb-1">
                  <div className="min-w-0">
                    <Link href={ROUTES.offerFullScreen(app.jobOfferId)} className="text-sm font-semibold text-foreground hover:text-brand-text hover:underline">
                      {app.jobOfferTitle}
                    </Link>
                    {app.companyName && (
                      <p className="text-xs">
                        <Link href={ROUTES.companyPublic(app.companyId)} className="text-muted-foreground hover:text-brand-text hover:underline">
                          {app.companyName}
                        </Link>
                      </p>
                    )}
                  </div>
                  <ApplicationStatusBadge status={app.status} className="shrink-0" />
                </div>
                <p className="text-xs text-muted-foreground mt-2">
                  Postulado el {formatDate(app.appliedAt)}
                </p>
              </div>

              <div className="flex items-center gap-1 shrink-0">
                <Button asChild variant="ghost" size="icon-sm" className="text-muted-foreground hover:text-foreground">
                  <Link href={ROUTES.offerFullScreen(app.jobOfferId)} aria-label={`Ver oferta ${app.jobOfferTitle ?? ''}`.trim()}>
                    <ExternalLink />
                  </Link>
                </Button>
                {app.status === 'PENDING' && (
                  <Button
                    variant="ghost"
                    size="icon-sm"
                    onClick={() => withdraw(app.id)}
                    disabled={withdrawing}
                    aria-label="Retirar postulación"
                    className="text-muted-foreground hover:bg-danger-tint hover:text-danger-text"
                  >
                    <Trash2 />
                  </Button>
                )}
              </div>
            </Card>
          ))}

          <Pagination
            page={view.page}
            totalPages={view.totalPages}
            totalElements={view.totalElements}
            onPageChange={(p) => setParams({ page: p })}
          />
        </div>
      )}
    </div>
  )
}

export default function ApplicationsPage() {
  return (
    <Suspense>
      <Applications />
    </Suspense>
  )
}
