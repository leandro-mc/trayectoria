import type { CandidatePublicProfileResponse, CompanyPublicProfileResponse } from '@/features/profiles/types/profiles.types'
import { getDb } from '../db/store'
import type { OfferRecord } from '../db/types'
import { forbidden, notFound } from '../http/errors'
import { pathId } from '../http/request'
import { publicRoute, route } from '../http/router'
import { toCandidateProfile, toCompanyProfile, toOfferSummary } from '../mappers'
import { newestFirst } from './ordering'

const newest = newestFirst<OfferRecord>((o) => o.createdAt)

/**
 * Profiles seen by someone else. Register after the candidate and company routes: their literal
 * '/candidates/me' and '/companies/me' must win over ':id'.
 */
export function registerProfileRoutes(): void {
  publicRoute('GET', '/companies/:id', (req) => {
    const id = pathId(req)
    const db = getDb()
    const company = db.companies.find((c) => c.userId === id)
    if (!company) throw notFound(`Company not found: ${id}`)

    const { userId, companyName, industry, about, website, logoUrl, location } = toCompanyProfile(company)
    const data: CompanyPublicProfileResponse = {
      userId, companyName, industry, about, website, logoUrl, location,
      activeOffers: db.offers.filter((o) => o.companyId === id && o.status === 'ACTIVE').sort(newest).map(toOfferSummary),
    }
    return { status: 200, data }
  })

  // Only for companies the candidate applied to, as in the backend.
  route('GET', '/candidates/:id', 'COMPANY', (req, user) => {
    const id = pathId(req)
    const db = getDb()
    const ownOffers = new Set(db.offers.filter((o) => o.companyId === user.id).map((o) => o.id))
    if (!db.applications.some((a) => a.candidateId === id && ownOffers.has(a.jobOfferId))) {
      throw forbidden('You can only view candidates who applied to your offers')
    }
    const candidate = db.candidates.find((c) => c.userId === id)
    if (!candidate) throw notFound(`Candidate profile not found: ${id}`)

    const data: CandidatePublicProfileResponse & { phone?: unknown; birthdate?: unknown } = toCandidateProfile(candidate)
    delete data.phone
    delete data.birthdate
    return { status: 200, data }
  })
}
