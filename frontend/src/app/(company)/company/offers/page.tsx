'use client'

import { Suspense } from 'react'
import Link from 'next/link'
import { ListChecks, Plus, SearchX, X } from 'lucide-react'
import { FilterChip, FilterChipRow } from '@/components/shared/data/FilterChip'
import { Pagination } from '@/components/shared/data/Pagination'
import { EmptyState } from '@/components/shared/feedback/EmptyState'
import { SearchInput } from '@/components/shared/forms/SearchInput'
import { PageHeader } from '@/components/shared/layout/PageHeader'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { ErrorAlert } from '@/components/ui/error-alert'
import { NativeSelect } from '@/components/ui/native-select'
import { JOB_TYPE_LABELS, WORK_MODE_LABELS } from '@/config/constants'
import { ROUTES } from '@/config/routes'
import { OfferRow, OfferRowSkeleton } from '@/features/company/components/OfferRow'
import { useAllMyJobOffers } from '@/features/jobs/hooks/useJobOffers'
import { matchesQuery, paginateLocal } from '@/lib/utils/search'
import { useQueryState } from '@/lib/navigation/hooks'
import type { JobStatus } from '@/types/global.types'

type StatusFilter = JobStatus | 'ALL'

const PAGE_SIZE = 10

const STATUS_TABS: { label: string; value: StatusFilter }[] = [
  { label: 'Todas',      value: 'ALL'    },
  { label: 'Activas',    value: 'ACTIVE' },
  { label: 'Borradores', value: 'DRAFT'  },
  { label: 'Cerradas',   value: 'CLOSED' },
]

const NO_FILTERS = { q: null, status: null, workMode: null, jobType: null }

function CompanyOffers() {
  const [params, setParams] = useQueryState()
  const { data: offers, isLoading, isError } = useAllMyJobOffers()

  const page     = Number(params.get('page') ?? 0) || 0
  const query    = params.get('q') ?? ''
  const status   = STATUS_TABS.find((t) => t.value === params.get('status'))?.value ?? 'ALL'
  const workMode = Object.keys(WORK_MODE_LABELS).find((v) => v === params.get('workMode')) ?? ''
  const jobType  = Object.keys(JOB_TYPE_LABELS).find((v) => v === params.get('jobType')) ?? ''
  const isFiltered = query !== '' || status !== 'ALL' || workMode !== '' || jobType !== ''

  const change = (next: Record<string, string | null>) => setParams({ ...next, page: null })

  // Everything but the status first, so each status tab can show its own count.
  const found = (offers ?? []).filter((o) =>
    (!workMode || o.workMode === workMode) &&
    (!jobType || o.jobType === jobType) &&
    matchesQuery(query, [o.title, o.location, ...o.skills.map((s) => s.name)]),
  )
  const shown = found.filter((o) => status === 'ALL' || o.status === status)
  const view  = paginateLocal(shown, page, PAGE_SIZE)
  const total = offers?.length ?? 0

  return (
    <div>
      <PageHeader
        title="Mis ofertas"
        description="Gestioná tus publicaciones de trabajo"
        className="mb-5"
        actions={
          <Button asChild>
            <Link href={ROUTES.newOffer}>
              <Plus />
              Nueva oferta
            </Link>
          </Button>
        }
      />

      <div className="mb-3 flex flex-col gap-2 sm:flex-row">
        <SearchInput
          value={query}
          onChange={(value) => change({ q: value })}
          placeholder="Buscar por puesto, ubicación o habilidad..."
          label="Buscar en tus ofertas"
          className="flex-1"
        />
        <div className="flex gap-2">
          <NativeSelect
            aria-label="Filtrar por modalidad"
            value={workMode}
            onChange={(e) => change({ workMode: e.target.value })}
            className="h-9 flex-1 text-sm sm:w-40"
          >
            <option value="">Toda modalidad</option>
            {Object.entries(WORK_MODE_LABELS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </NativeSelect>
          <NativeSelect
            aria-label="Filtrar por jornada"
            value={jobType}
            onChange={(e) => change({ jobType: e.target.value })}
            className="h-9 flex-1 text-sm sm:w-44"
          >
            <option value="">Toda jornada</option>
            {Object.entries(JOB_TYPE_LABELS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </NativeSelect>
        </div>
      </div>

      <div className="mb-2">
        <FilterChipRow label="Filtrar por estado">
          {STATUS_TABS.map((tab) => (
            <FilterChip key={tab.value} active={status === tab.value} onClick={() => change({ status: tab.value === 'ALL' ? null : tab.value })}>
              {tab.label}
              {offers && ` (${tab.value === 'ALL' ? found.length : found.filter((o) => o.status === tab.value).length})`}
            </FilterChip>
          ))}
          {isFiltered && (
            <Button
              variant="ghost"
              size="xs"
              onClick={() => change(NO_FILTERS)}
              className="shrink-0 rounded-full border border-danger-border text-danger-text hover:bg-danger-tint hover:text-danger-text"
            >
              <X />
              Limpiar
            </Button>
          )}
        </FilterChipRow>
      </div>

      {isError && <ErrorAlert>No se pudieron cargar tus ofertas.</ErrorAlert>}

      {!isError && (
        // No overflow-hidden: it would clip the rows' dropdown menus' focus rings.
        <Card>
          {isLoading && (
            <div className="divide-y divide-border-soft">
              {Array.from({ length: 4 }).map((_, i) => <OfferRowSkeleton key={i} />)}
            </div>
          )}

          {offers && total === 0 && (
            <EmptyState
              icon={ListChecks}
              title="No publicaste ofertas aún"
              description="Creá tu primera oferta y empezá a recibir postulaciones."
              action={{ label: 'Crear oferta', href: ROUTES.newOffer }}
            />
          )}

          {total > 0 && shown.length === 0 && (
            <EmptyState
              icon={SearchX}
              title="Sin resultados"
              description="Ninguna oferta coincide con la búsqueda o los filtros."
              action={{ label: 'Limpiar filtros', onClick: () => change(NO_FILTERS) }}
            />
          )}

          {view.content.length > 0 && (
            <div className="divide-y divide-border-soft">
              {view.content.map((offer) => <OfferRow key={offer.id} offer={offer} />)}
            </div>
          )}
        </Card>
      )}

      <Pagination
        className="mt-4"
        page={view.page}
        totalPages={view.totalPages}
        totalElements={view.totalElements}
        onPageChange={(p) => setParams({ page: p })}
      />
    </div>
  )
}

export default function CompanyOffersPage() {
  return (
    <Suspense>
      <CompanyOffers />
    </Suspense>
  )
}
