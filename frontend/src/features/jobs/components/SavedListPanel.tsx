// Left panel for /saved — list of saved offers, with a search box.
// "Quitar" unsaves without leaving the panel.
'use client'

import Link from 'next/link'
import { Bookmark, BookmarkX, SearchX } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { ErrorAlert } from '@/components/ui/error-alert'
import { CompactPagination } from '@/components/shared/data/Pagination'
import { SearchInput } from '@/components/shared/forms/SearchInput'
import { JobCardSkeleton } from '@/components/shared/feedback/PageSkeleton'
import { useAllSavedOffers, useUnsaveOffer } from '@/features/saved-offers/hooks/useSavedOffers'
import { useJobsParams } from '../hooks/useJobsParams'
import { JobOfferCard } from './JobOfferCard'
import { JOB_TYPE_LABELS, WORK_MODE_LABELS } from '@/config/constants'
import { ROUTES } from '@/config/routes'
import { matchesQuery, paginateLocal } from '@/lib/utils/search'

const PAGE_SIZE = 10

//  Unsave button

function UnsaveButton({ jobOfferId, onUnsave }: {
  jobOfferId: number
  onUnsave:   (id: number) => void
}) {
  return (
    <Button
      variant="outline"
      size="sm"
      onClick={(e) => { e.stopPropagation(); onUnsave(jobOfferId) }}
      className="text-xs text-muted-foreground hover:border-danger-border hover:bg-danger-tint hover:text-danger-text"
    >
      <BookmarkX />
      Quitar
    </Button>
  )
}

//  Component

export function SavedListPanel() {
  const { selectedId, keyword, page, selectJob, goBackToList, setFilter, setPage } = useJobsParams()
  const { data: offers, isLoading, isError } = useAllSavedOffers()
  const { mutate: unsave } = useUnsaveOffer()

  const matches = (offers ?? []).filter((o) => matchesQuery(keyword, [
    o.title, o.companyName, o.location,
    o.workMode && WORK_MODE_LABELS[o.workMode],
    o.jobType && JOB_TYPE_LABELS[o.jobType],
    ...o.skills.map((s) => s.name),
  ]))
  const view  = paginateLocal(matches, page, PAGE_SIZE)
  const total = offers?.length ?? 0

  return (
    <div className="flex flex-col h-full">

      {/*  Header  */}
      <div className="px-3 pt-3 pb-2.5 space-y-2 border-b border-border-soft shrink-0 bg-card">
        <div className="flex items-center gap-2">
          <Bookmark className="w-4 h-4 text-brand-text shrink-0" aria-hidden="true" />
          <h2 className="text-sm font-semibold text-foreground">
            Ofertas guardadas
          </h2>
        </div>

        <SearchInput
          value={keyword}
          onChange={(value) => setFilter('q', value)}
          placeholder="Buscar por puesto, empresa o habilidad..."
          label="Buscar en tus ofertas guardadas"
        />

        <p role="status" className="h-4 text-xs text-muted-foreground">
          {offers && (keyword
            ? `${matches.length} de ${total} ${total === 1 ? 'oferta guardada' : 'ofertas guardadas'}`
            : `${total} ${total === 1 ? 'oferta guardada' : 'ofertas guardadas'}`)}
        </p>
      </div>

      {/*  List  */}
      <div className="flex-1 overflow-y-auto px-3 py-2 space-y-2">

        {isLoading && (
          Array.from({ length: 5 }).map((_, i) => <JobCardSkeleton key={i} />)
        )}

        {isError && <ErrorAlert>No se pudieron cargar tus ofertas guardadas.</ErrorAlert>}

        {offers && total === 0 && (
          <div className="flex flex-col items-center py-16 text-center">
            <div className="w-12 h-12 rounded-2xl bg-muted flex items-center justify-center mx-auto mb-3">
              <Bookmark className="w-6 h-6 text-faint" />
            </div>
            <p className="text-sm font-medium text-muted-foreground mb-1">
              No tenés ofertas guardadas
            </p>
            <Link href={ROUTES.jobs} className="text-xs font-medium text-brand-text hover:underline">
              Explorar ofertas →
            </Link>
          </div>
        )}

        {total > 0 && matches.length === 0 && (
          <div className="flex flex-col items-center py-16 text-center">
            <SearchX className="w-8 h-8 text-faint mb-2" aria-hidden="true" />
            <p className="text-sm font-medium text-muted-foreground">Sin resultados</p>
            <Button variant="link" size="sm" onClick={() => setFilter('q', '')} className="mt-1 text-xs">
              Borrar búsqueda
            </Button>
          </div>
        )}

        {view.content.map((offer) => (
          <JobOfferCard
            key={offer.id}
            offer={offer}
            selected={selectedId === offer.id}
            onClick={() => selectJob(offer.id)}
            actions={
              <UnsaveButton
                jobOfferId={offer.id}
                onUnsave={(id) => {
                  unsave(id, {
                    onSuccess: () => {
                      // If the unsaved offer was selected, deselect it
                      if (selectedId === id) goBackToList()
                    },
                  })
                }}
              />
            }
          />
        ))}
      </div>

      <CompactPagination page={view.page} totalPages={view.totalPages} isLast={view.last} onPageChange={setPage} />
    </div>
  )
}
