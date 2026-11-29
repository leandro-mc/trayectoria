import type { CandidateProfileResponse } from '@/features/candidate/types/candidate.types'
import type { CompanyProfileResponse } from '@/features/company/types/company.types'
import type { JobOfferSummaryResponse } from '@/features/jobs/types/jobs.types'

/** What anyone may see of a company: no account e-mail, plus its open offers. */
export type CompanyPublicProfileResponse = Omit<CompanyProfileResponse, 'email'> & {
  activeOffers: JobOfferSummaryResponse[]
}

/** What a company sees of an applicant: contact and career data, without phone or birth date. */
export type CandidatePublicProfileResponse = Omit<CandidateProfileResponse, 'phone' | 'birthdate'>
