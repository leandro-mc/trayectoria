'use client'

import { Logo } from '@/components/shared/brand/Logo'
import { HOME_ROUTE } from '@/config/navigation'
import { useNavStore } from '@/stores/nav.store'
import type { UserRole } from '@/types/global.types'
import { AccountMenu } from './AccountMenu'
import { Breadcrumbs } from './Breadcrumbs'
import { SidebarToggle } from './SidebarToggle'
import { ThemeToggle } from './ThemeToggle'

/**
 * Slim bar above every signed-in page, always in view: the sidebar control, the way back and
 * where you are, the theme and your account.
 */
export function AppHeader({ role }: { role: UserRole }) {
  const atStart = useNavStore((s) => s.trail.length <= 1)

  return (
    <header className="chrome flex h-12 shrink-0 items-center justify-between gap-3 border-b border-border bg-card px-3 sm:px-4 lg:pl-2">
      <div className="flex min-w-0 items-center gap-2">
        <SidebarToggle className="hidden lg:inline-flex" />
        {/* Separates the layout control from the navigation ones. */}
        <span aria-hidden="true" className="hidden h-5 w-px shrink-0 bg-border lg:block" />

        {/* On a phone there is no sidebar, so the monogram lives here while at the start of a section. */}
        {atStart && <Logo href={HOME_ROUTE[role]} collapsed className="shrink-0 lg:hidden" />}
        <Breadcrumbs />
      </div>

      <div className="flex shrink-0 items-center gap-1.5">
        <ThemeToggle />
        <span aria-hidden="true" className="h-5 w-px bg-border" />
        <AccountMenu role={role} />
      </div>
    </header>
  )
}
