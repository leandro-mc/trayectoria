'use client'

import Link from 'next/link'
import { LayoutDashboard } from 'lucide-react'
import { Breadcrumbs } from './Breadcrumbs'
import { DemoBadgeSlot } from './DemoBadgeSlot'
import { ThemeToggle } from './ThemeToggle'
import { useAuthStore } from '@/stores/auth.store'
import { HOME_ROUTE } from '@/config/navigation'
import { ROUTES } from '@/config/routes'
import { Logo } from '@/components/shared/brand/Logo'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import { useNavStore } from '@/stores/nav.store'

interface PublicNavbarProps {
  hideAuthButtons?: boolean
}

export function PublicNavbar({ hideAuthButtons = false }: PublicNavbarProps) {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated)
  const role            = useAuthStore((s) => s.user?.role)

  const dashboardHref   = role ? HOME_ROUTE[role] : ROUTES.dashboard
  // Not on sign-in and sign-up pages (the ones that hide the buttons): those are forms, not a place in the app.
  const showTrail       = !hideAuthButtons
  const deeper          = useNavStore((s) => s.trail.length > 1) && showTrail

  return (
    <header className="chrome sticky top-0 z-20 h-12 shrink-0 flex items-center justify-between gap-2 px-3 sm:px-6 border-b border-border bg-card/80 backdrop-blur-sm">

      <div className="flex min-w-0 items-center gap-2 sm:gap-4">
        {/* On a phone the breadcrumb needs the room, so only the monogram stays. */}
        <Logo href={ROUTES.publicJobs} collapsed={showTrail} className={cn('shrink-0 sm:hidden', deeper && 'hidden')} />
        <Logo href={ROUTES.publicJobs} className="hidden shrink-0 sm:flex" />
        {showTrail && <Breadcrumbs />}
      </div>

      {/* Right side */}
      <div className="flex shrink-0 items-center gap-1 sm:gap-2">
        <DemoBadgeSlot />
        <span className={cn('contents', deeper && 'hidden sm:contents')}>
          <ThemeToggle />
        </span>

        {!hideAuthButtons && (
          isAuthenticated ? (
            <Button asChild size="sm" className="h-7 text-xs sm:gap-2">
              <Link href={dashboardHref}>
                <LayoutDashboard className="w-3.5 h-3.5 sm:w-4 sm:h-4" />
                Mi panel
              </Link>
            </Button>
          ) : (
            <>
              <Button asChild variant="outline" size="sm" className="h-7 text-xs">
                <Link href={ROUTES.login}>
                  Iniciar sesión
                </Link>
              </Button>
              <Button asChild size="sm" className="h-7 text-xs">
                <Link href={ROUTES.register}>
                  Registrarse
                </Link>
              </Button>
            </>
          )
        )}
      </div>
    </header>
  )
}
