'use client'

import { Logo } from '@/components/shared/brand/Logo'
import { SidebarLink } from './SidebarLink'
import { SidebarToggle } from './SidebarToggle'
import { useActiveSection, useMenuNavigation } from '@/lib/navigation/hooks'
import { HOME_ROUTE, NAV_ITEMS, getActiveHref } from '@/config/navigation'
import { cn } from '@/lib/utils'
import { useUIStore } from '@/stores/ui.store'
import { usePathname } from 'next/navigation'
import type { UserRole } from '@/types/global.types'

/** Desktop navigation for both roles; only the nav list differs (config/navigation.ts). */
export function Sidebar({ role }: { role: UserRole }) {
  const pathname   = usePathname()
  const collapsed  = useUIStore((s) => s.sidebarCollapsed)
  const section    = useActiveSection()
  const fromMenu   = useMenuNavigation()

  const items      = NAV_ITEMS[role]
  const activeHref = getActiveHref(section ?? pathname, items)

  return (
    <aside
      className={cn(
        'chrome hidden shrink-0 flex-col border-r border-border bg-card transition-all duration-300 lg:flex',
        collapsed ? 'w-16' : 'w-60',
      )}
    >
      {/* Open: logo and toggle share the top row. Closed: the toggle drops just below the logo.
          Same elements in both, so keyboard focus stays on the button when it moves. */}
      <div className={cn(
        'flex shrink-0 items-center',
        collapsed ? 'flex-col gap-2' : 'h-12 justify-between gap-2 border-b border-border pl-4 pr-2',
      )}>
        <div className={cn('min-w-0', collapsed && 'flex h-12 w-full items-center justify-center border-b border-border')}>
          <Logo href={HOME_ROUTE[role]} collapsed={collapsed} />
        </div>
        <SidebarToggle />
      </div>

      <nav aria-label="Principal" className={cn('flex-1 space-y-0.5 overflow-y-auto px-2 pb-4', collapsed ? 'pt-2' : 'pt-4')}>
        {items.map(({ href, icon, label }) => (
          <SidebarLink
            key={href}
            href={href}
            icon={icon}
            label={label}
            collapsed={collapsed}
            isActive={href === activeHref}
            onClick={fromMenu(href)}
          />
        ))}
      </nav>
    </aside>
  )
}
