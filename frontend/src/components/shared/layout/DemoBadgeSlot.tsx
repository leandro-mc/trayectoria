'use client'

import { lazy, Suspense } from 'react'
import { isDemoMode } from '@/config/env'

// React.lazy (not next/dynamic): Turbopack lists a chunk in next/dynamic's SSR preload manifest
// that it never emits, which shows up as a 404 in the console. Loading through import() keeps the
// badge (and the rest of the demo layer) out of the bundle when the demo is off.
const DemoBadge = isDemoMode ? lazy(() => import('@/demo').then((m) => ({ default: m.DemoBadge }))) : null

/** Where the top bars show that this is the demo. Renders nothing otherwise. */
export function DemoBadgeSlot() {
  if (!DemoBadge) return null
  return (
    <Suspense fallback={null}>
      <DemoBadge />
    </Suspense>
  )
}
