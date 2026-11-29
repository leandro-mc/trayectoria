'use client'

import { SlidersHorizontal, X } from 'lucide-react'
import { useJobOffers } from '../hooks/useJobOffers'
import { useJobsParams } from '../hooks/useJobsParams'
import { JobOfferCard } from './JobOfferCard'
import { SaveButton } from './SaveButton'
import { useAuthStore } from '@/stores/auth.store'
import { WORK_MODE_LABELS, JOB_TYPE_LABELS } from '@/config/constants'
import type { WorkMode, JobType } from '@/types/global.types'
import { JobCardSkeleton } from '@/components/shared/feedback/PageSkeleton'
import { FilterChip, FilterChipRow } from '@/components/shared/data/FilterChip'
import { SearchInput } from '@/components/shared/forms/SearchInput'
import { CompactPagination } from '@/components/shared/data/Pagination'
import { Button } from '@/components/ui/button'

//  Component 

export function JobListPanel() {
  const isCandidate = useAuthStore((s) => s.user?.role === 'CANDIDATE')

  const {
    selectedId,
    filterParams,
    keyword, workMode, jobType,
    page,
    selectJob,
    setFilter,
    setPage,
  } = useJobsParams()

  // filterParams is already typed as ListJobOffersParams — pass it directly
  const { data, isLoading, isFetching } = useJobOffers({
    ...filterParams,
    size: 12,
  })

  const hasFilters = !!(keyword || workMode || jobType)

  function clearFilters() {
    setFilter('q', '')
    setFilter('workMode', '')
    setFilter('jobType', '')
  }

  return (
    <div className="flex flex-col h-full">

      {/*  Search + filters  */}
      <div className="px-3 pt-3 pb-2 space-y-1.5 border-b border-border-soft shrink-0 bg-card">

        {/* Search */}
        <SearchInput
          value={keyword}
          onChange={(value) => setFilter('q', value)}
          placeholder="Buscar por título..."
          label="Buscar ofertas por título"
        />

        {/* Filter pills — iterate over typed constants */}
        <FilterChipRow label="Filtrar ofertas">
          {(Object.keys(WORK_MODE_LABELS) as WorkMode[]).map((value) => (
            <FilterChip key={value} active={workMode === value} onClick={() => setFilter('workMode', workMode === value ? '' : value)}>
              {WORK_MODE_LABELS[value]}
              </FilterChip>
          ))}

          <span aria-hidden="true" className="h-5 w-px shrink-0 bg-border" />

          {(Object.keys(JOB_TYPE_LABELS) as JobType[]).map((value) => (
            <FilterChip key={value} active={jobType === value} onClick={() => setFilter('jobType', jobType === value ? '' : value)}>
              {JOB_TYPE_LABELS[value]}
              </FilterChip>
          ))}

          {hasFilters && (
            <Button
              variant="ghost"
              size="xs"
              onClick={clearFilters}
              className="shrink-0 rounded-full border border-danger-border text-danger-text hover:bg-danger-tint hover:text-danger-text"
            >
              <X />
              Limpiar
            </Button>
          )}
        </FilterChipRow>

        {/* Results count */}
        <div className="flex items-center justify-between h-5">
          <p className="text-xs text-muted-foreground">
            {data
              ? `${data.totalElements} oferta${data.totalElements !== 1 ? 's' : ''}`
              : ' '
            }
          </p>
          {isFetching && !isLoading && (
            <span className="text-xs text-brand-text">Actualizando...</span>
          )}
        </div>
      </div>

      {/*  List  */}
      <div className="flex-1 overflow-y-auto px-3 py-2 space-y-2">
        {isLoading && (
          Array.from({ length: 6 }).map((_, i) => <JobCardSkeleton key={i} />)
        )}

        {!isLoading && data?.content.length === 0 && (
          <div className="flex flex-col items-center py-16 text-center">
            <SlidersHorizontal className="w-8 h-8 text-faint mb-2" />
            <p className="text-sm font-medium text-muted-foreground">
              Sin resultados
            </p>
            <p className="text-xs text-muted-foreground mt-1">
              Probá ajustando los filtros
            </p>
          </div>
        )}

        {!isLoading && data?.content.map((offer) => (
          <JobOfferCard
            key={offer.id}
            offer={offer}
            selected={selectedId === offer.id}
            onClick={() => selectJob(offer.id)}
            actions={isCandidate ? <SaveButton jobOfferId={offer.id} size="sm" /> : undefined}
          />
        ))}
      </div>

      {data && <CompactPagination page={page} totalPages={data.totalPages} isLast={data.last} onPageChange={setPage} />}
    </div>
  )
}
