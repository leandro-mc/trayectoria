'use client'

import { useEffect } from 'react'
import { usePathname, useSearchParams } from 'next/navigation'
import { describeLocation } from '@/lib/navigation/trail'
import { useAuthStore } from '@/stores/auth.store'
import { useNavStore } from '@/stores/nav.store'

/** Keeps the trail in step with the address. Renders nothing; mounted once for the whole app. */
export function NavigationTracker() {
  const pathname = usePathname()
  const search   = useSearchParams().toString()
  const email    = useAuthStore((s) => s.user?.email ?? null)
  const role     = useAuthStore((s) => s.user?.role ?? null)
  const visit    = useNavStore((s) => s.visit)
  const restart  = useNavStore((s) => s.restart)

  useEffect(() => {
    const href = search ? `${pathname}?${search}` : pathname
    visit(href, describeLocation(pathname, new URLSearchParams(search), role), email)
  }, [pathname, search, email, role, restart, visit])

  return null
}
