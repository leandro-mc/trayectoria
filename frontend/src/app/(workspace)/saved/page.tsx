import { Suspense } from 'react'
import { SavedPageContent } from '@/features/jobs/components/SavedPageContent'

export default function SavedPage() {
  return (
    <Suspense>
      <SavedPageContent />
    </Suspense>
  )
}
