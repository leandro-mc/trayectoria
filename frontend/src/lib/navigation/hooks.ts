'use client'

import { useCallback } from 'react'
import { useSearchParams } from 'next/navigation'

/**
 * Filters kept in the address, so that coming back to a list finds it as it was left.
 * Uses the History API directly: instant, with no round trip while typing.
 * Needs a <Suspense> boundary above, like every useSearchParams user.
 */
export function useQueryState() {
  const params = useSearchParams()

  const setParams = useCallback((updates: Record<string, string | number | null>) => {
    const next = new URLSearchParams(window.location.search)
    for (const [name, value] of Object.entries(updates)) {
      if (value === null || value === '' || value === 0) next.delete(name)
      else next.set(name, String(value))
    }
    const query = next.toString()
    window.history.replaceState(null, '', query ? `?${query}` : window.location.pathname)
  }, [])

  return [params, setParams] as const
}
