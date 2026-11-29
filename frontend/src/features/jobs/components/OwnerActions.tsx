'use client'

import Link from 'next/link'
import { Pencil, Users } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { ROUTES } from '@/config/routes'
import { useCompanyProfile } from '@/features/company/hooks/useCompany'
import type { JobOfferResponse } from '../types/jobs.types'

/** Management shortcuts on a company's own offer while browsing the job board. Render for companies only. */
export function OwnerActions({ offer }: { offer: JobOfferResponse }) {
  const { data: company } = useCompanyProfile()
  if (company?.userId !== offer.companyId) return null

  return (
    <div className="mb-4 flex flex-wrap gap-2">
      <Button asChild className="text-xs">
        <Link href={ROUTES.editOffer(offer.id)}>
          <Pencil />
          Editar oferta
        </Link>
      </Button>
      <Button asChild variant="outline" className="text-xs">
        <Link href={ROUTES.offerApplications(offer.id)}>
          <Users />
          Ver postulantes
        </Link>
      </Button>
    </div>
  )
}
