import { Suspense } from 'react'
import { JobsPageContent } from '@/features/jobs/components/JobsPageContent'

// useSearchParams() requires Suspense in Next.js App Router
export default function JobsPage() {
  return (
    <Suspense>
      <JobsPageContent />
    </Suspense>
  )
}
