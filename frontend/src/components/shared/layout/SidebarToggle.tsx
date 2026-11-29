'use client'

import { PanelLeftClose, PanelLeftOpen } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { useUIStore } from '@/stores/ui.store'

/** Collapses and expands the sidebar, from its top. */
export function SidebarToggle() {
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
      className="shrink-0 text-muted-foreground hover:text-foreground"
    >
      <Icon />
    </Button>
  )
}
