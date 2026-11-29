'use client'

import { usePathname } from 'next/navigation'
import { Logo } from '@/components/shared/brand/Logo'
import { HOME_ROUTE, NAV_ITEMS, getActiveHref } from '@/config/navigation'
import type { UserRole } from '@/types/global.types'
import { AccountMenu } from './AccountMenu'
import { ThemeToggle } from './ThemeToggle'

/** Pages outside the navigation that still deserve a name in the header. */
const OTHER_SECTIONS: ReadonlyArray<[prefix: string, label: string]> = [
  ['/companies/',  'Perfil de empresa'],
  ['/candidates/', 'Perfil del candidato'],
]

/** Slim bar above every signed-in page: where you are, the theme and your account. */
export function AppHeader({ role }: { role: UserRole }) {
  const pathname = usePathname()
  const items    = NAV_ITEMS[role]
  // Sub-pages (e.g. /company/offers/3/edit) count as part of their section here.
  const active   = getActiveHref(pathname, items.map((i) => ({ ...i, matchPrefix: true })))
  const section  =
    OTHER_SECTIONS.find(([prefix]) => pathname.startsWith(prefix))?.[1] ??
    items.find((i) => i.href === active)?.label

  return (
    <header className="flex h-12 shrink-0 items-center justify-between gap-3 border-b border-border bg-card px-4 sm:px-5">
      {/* On a phone there is no sidebar, so the logo lives here. */}
      <Logo href={HOME_ROUTE[role]} className="min-w-0 lg:hidden" />
      <p className="hidden truncate text-xs font-medium text-muted-foreground lg:block">{section}</p>

      <div className="flex shrink-0 items-center gap-1.5">
        <ThemeToggle />
        <span aria-hidden="true" className="h-5 w-px bg-border" />
        <AccountMenu role={role} />
      </div>
    </header>
  )
}
