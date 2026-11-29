'use client'

import { ExternalLink, Info, RotateCcw } from 'lucide-react'
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu'
import { resetDemoData } from '../db/store'
import { REPOSITORY_URL } from './constants'

/**
 * Small "Demo" tag in the top bar while the demo is active. The explanation and the actions
 * open on demand, so it is always there without competing with the app.
 */
export function DemoBadge() {
  function reset() {
    resetDemoData()
    // A reload drops every cached query; a stale list would otherwise still show the old data.
    window.location.reload()
  }

  return (
    <DropdownMenu>
      <DropdownMenuTrigger
        aria-label="Modo demo: datos ficticios"
        title="Modo demo: datos ficticios"
        className="flex h-7 shrink-0 items-center gap-1 rounded-full border border-border px-1.5 text-xs font-medium text-muted-foreground outline-none transition-colors hover:bg-hover hover:text-foreground focus-visible:ring-[3px] focus-visible:ring-ring/50 data-[state=open]:bg-hover sm:px-2.5"
      >
        <Info className="size-3.5" aria-hidden="true" />
        {/* On a phone the icon alone leaves room for the breadcrumb. */}
        <span className="hidden sm:inline">Demo</span>
      </DropdownMenuTrigger>

      <DropdownMenuContent align="end" className="w-72">
        <p className="border-b border-border-soft px-3 py-2 text-xs leading-relaxed text-muted-foreground">
          <strong className="font-semibold text-foreground">Modo demo:</strong> estás viendo datos ficticios
          porque este despliegue no tiene un backend conectado (proyecto de portafolio). Tus cambios se
          guardan solo en tu navegador.
        </p>
        <DropdownMenuItem onSelect={reset} className="mt-1">
          <RotateCcw />
          Restablecer datos de demo
        </DropdownMenuItem>
        <DropdownMenuItem asChild>
          <a href={REPOSITORY_URL} target="_blank" rel="noopener noreferrer">
            <ExternalLink />
            Ver repositorio
          </a>
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
