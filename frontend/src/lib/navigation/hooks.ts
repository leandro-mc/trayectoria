'use client'

import { useCallback, useEffect, type MouseEvent } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'
import { useNavStore } from '@/stores/nav.store'

/** Gives the breadcrumb the real name of what is on screen, once it has loaded. */
export function useEntityTitle(titleId: string | null, title: string | null | undefined) {
  const setTitle = useNavStore((s) => s.setTitle)

  useEffect(() => {
    if (titleId && title) setTitle(titleId, title)
  }, [titleId, title, setTitle])
}

/**
 * Click handler for menu links (sidebar, bottom bar, logo, account menu): picking a section
 * there starts a new trail. Opening it in another tab leaves this one alone.
 */
export function useMenuNavigation() {
  const startOver = useNavStore((s) => s.startOver)

  return useCallback(
    (href: string) => (event?: MouseEvent) => {
      if (event && (event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey)) return
      startOver(href)
    },
    [startOver],
  )
}

/** The menu entry the user is in: that of the nearest step of the trail that has one. */
export function useActiveSection(): string | undefined {
  return useNavStore((s) => s.trail.findLast((node) => node.section)?.section)
}

/** Returns to the previous view of the trail, e.g. after saving a form. */
export function useGoBack() {
  const router = useRouter()

  return useCallback(
    (fallback: string) => router.push(useNavStore.getState().trail.at(-2)?.href ?? fallback),
    [router],
  )
}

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
