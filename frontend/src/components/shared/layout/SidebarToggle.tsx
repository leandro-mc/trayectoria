'use client'

import { PanelLeftClose, PanelLeftOpen } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import { useUIStore } from '@/stores/ui.store'

/**
 * Collapses and expands the sidebar. It lives at the top, in the header, next to the edge it
 * moves, and stays in the same place in both states. Desktop only: phones have no sidebar.
 */
export function SidebarToggle({ className }: { className?: string }) {
  const collapsed     = useUIStore((s) => s.sidebarCollapsed)
  const toggleSidebar = useUIStore((s) => s.toggleSidebar)

  const Icon  = collapsed ? PanelLeftOpen : PanelLeftClose
  const label = collapsed ? 'Expandir barra lateral' : 'Contraer barra lateral'

  return (
    <Button
      variant="ghost"
      size="icon-sm"
      onClick={toggleSidebar}
      aria-label={label}
      aria-expanded={!collapsed}
      title={label}
      className={cn('shrink-0 text-muted-foreground hover:text-foreground', className)}
    >
      <Icon />
    </Button>
  )
}
