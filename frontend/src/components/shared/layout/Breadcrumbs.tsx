'use client'

import { Fragment } from 'react'
import Link from 'next/link'
import { ArrowLeft, ChevronRight, MoreHorizontal } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu'
import type { TrailNode } from '@/lib/navigation/trail'
import { cn } from '@/lib/utils'
import { useNavStore } from '@/stores/nav.store'

/** Longer trails fold their middle steps into a "…" menu. */
const MAX_VISIBLE = 4

function useLabel() {
  const titles = useNavStore((s) => s.titles)
  return (node: TrailNode) => (node.titleId && titles[node.titleId]) || node.label
}

/**
 * Back button plus breadcrumb. Back is always in the same place, disabled when there is
 * nowhere to return to. On narrow screens only the current step is written out, since the
 * button already covers the way up.
 */
export function Breadcrumbs({ className }: { className?: string }) {
  const trail = useNavStore((s) => s.trail)
  const label = useLabel()

  const current  = trail.at(-1)
  const previous = trail.at(-2)
  if (!current) return null

  const folded = trail.length > MAX_VISIBLE ? trail.slice(1, -2) : []
  const shown  = folded.length > 0 ? [trail[0]!, ...trail.slice(-2)] : trail
  const backName = previous ? `Regresar a ${label(previous)}` : 'No hay una sección anterior'

  return (
    <nav aria-label="Ruta de navegación" className={cn('flex min-w-0 items-center gap-1.5', className)}>
      {previous ? (
        <Button asChild variant="ghost" size="icon-sm" className="text-body hover:text-foreground">
          <Link href={previous.href} aria-label={backName} title={backName}>
            <ArrowLeft />
          </Link>
        </Button>
      ) : (
        <Button variant="ghost" size="icon-sm" disabled aria-label={backName} className="text-body">
          <ArrowLeft />
        </Button>
      )}
      <span aria-hidden="true" className="h-5 w-px shrink-0 bg-border" />

      <ol className="flex min-w-0 items-center gap-1 pl-1 text-xs">
        {shown.map((node, index) => {
          const isCurrent = node.key === current.key
          return (
            <Fragment key={node.key}>
              {index > 0 && (
                <li aria-hidden="true" className="hidden shrink-0 text-subtle md:block">
                  <ChevronRight className="size-3.5" />
                </li>
              )}

              {index === 1 && folded.length > 0 && (
                <>
                  <li className="hidden shrink-0 md:block">
                    <DropdownMenu>
                      <DropdownMenuTrigger
                        aria-label="Ver pasos intermedios"
                        className="flex rounded-md p-1 text-muted-foreground outline-none hover:bg-hover hover:text-foreground focus-visible:ring-[3px] focus-visible:ring-ring/50"
                      >
                        <MoreHorizontal className="size-3.5" aria-hidden="true" />
                      </DropdownMenuTrigger>
                      <DropdownMenuContent align="start">
                        {folded.map((step) => (
                          <DropdownMenuItem key={step.key} asChild>
                            <Link href={step.href}>{label(step)}</Link>
                          </DropdownMenuItem>
                        ))}
                      </DropdownMenuContent>
                    </DropdownMenu>
                  </li>
                  <li aria-hidden="true" className="hidden shrink-0 text-subtle md:block">
                    <ChevronRight className="size-3.5" />
                  </li>
                </>
              )}

              {isCurrent ? (
                <li className="min-w-0">
                  <span aria-current="page" title={label(node)} className="block max-w-64 truncate px-1 font-semibold text-foreground">
                    {label(node)}
                  </span>
                </li>
              ) : (
                <li className="hidden min-w-0 md:block">
                  <Link
                    href={node.href}
                    title={label(node)}
                    className="block max-w-40 truncate rounded-md px-1 py-0.5 font-medium text-muted-foreground outline-none hover:text-brand-text hover:underline focus-visible:ring-[3px] focus-visible:ring-ring/50"
                  >
                    {label(node)}
                  </Link>
                </li>
              )}
            </Fragment>
          )
        })}
      </ol>
    </nav>
  )
}
