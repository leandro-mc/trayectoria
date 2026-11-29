'use client'

import { ChevronLeft, ChevronRight } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Logo } from '@/components/shared/brand/Logo'
import { SidebarLink } from './SidebarLink'
import { useActiveSection, useMenuNavigation } from '@/lib/navigation/hooks'
import { HOME_ROUTE, NAV_ITEMS, getActiveHref } from '@/config/navigation'
import { cn } from '@/lib/utils'
import { useUIStore } from '@/stores/ui.store'
import { usePathname } from 'next/navigation'
import type { UserRole } from '@/types/global.types'

/** Desktop navigation for both roles; only the nav list differs (config/navigation.ts). */
export function Sidebar({ role }: { role: UserRole }) {
  const pathname      = usePathname()
  const collapsed     = useUIStore((s) => s.sidebarCollapsed)
  const toggleSidebar = useUIStore((s) => s.toggleSidebar)

  const section    = useActiveSection()
  const fromMenu   = useMenuNavigation()

  const items      = NAV_ITEMS[role]
  const activeHref = getActiveHref(section ?? pathname, items)

  return (
    <aside
      className={cn(
        'hidden shrink-0 flex-col border-r border-border bg-card transition-all duration-300 lg:flex',
        collapsed ? 'w-16' : 'w-60',
      )}
    >
      <div className={cn(
        'flex h-12 shrink-0 items-center border-b border-border',
        collapsed ? 'justify-center px-2' : 'px-4',
      )}>
        <Logo href={HOME_ROUTE[role]} collapsed={collapsed} />
      </div>

      <nav aria-label="Principal" className="flex-1 space-y-0.5 overflow-y-auto px-2 py-4">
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

      <div className={cn('flex shrink-0 border-t border-border p-2', collapsed ? 'justify-center' : 'justify-end')}>
        <Button
          variant="ghost"
          size="icon-sm"
          onClick={toggleSidebar}
          className="text-muted-foreground hover:text-foreground"
          aria-label={collapsed ? 'Expandir barra lateral' : 'Contraer barra lateral'}
        >
          {collapsed ? <ChevronRight /> : <ChevronLeft />}
        </Button>
      </div>
    </aside>
  )
}
