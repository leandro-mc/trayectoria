import Link from 'next/link'
import type { LucideIcon } from 'lucide-react'
import { Card } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { cn } from '@/lib/utils'
import type { StatusTone } from '@/config/constants'

const TONES: Record<StatusTone, string> = {
  neutral: 'bg-muted text-muted-foreground',
  brand:   'bg-brand-tint text-brand-text',
  success: 'bg-success-tint text-success-text',
  warning: 'bg-warning-tint text-warning-text',
  danger:  'bg-danger-tint text-danger-text',
}

interface StatTileProps {
  icon:   LucideIcon
  label:  string
  /** Undefined while loading. */
  value:  number | undefined
  /** Short context under the number, e.g. "de 4 enviadas". */
  hint?:  string
  tone?:  StatusTone
  href:   string
}

/** A headline number that links to the list behind it. */
export function StatTile({ icon: Icon, label, value, hint, tone = 'neutral', href }: StatTileProps) {
  return (
    <Card asChild padding="sm" interactive>
      <Link href={href} className="flex min-w-0 flex-col">
        <span className="flex items-start justify-between gap-2">
          <span className="text-xs font-medium text-muted-foreground">{label}</span>
          <span aria-hidden="true" className={cn('flex size-7 shrink-0 items-center justify-center rounded-lg', TONES[tone])}>
            <Icon className="size-3.5" />
          </span>
        </span>
        {value === undefined ? (
          <Skeleton className="mt-2 h-8 w-12 rounded-lg" />
        ) : (
          <span className="mt-1 text-2xl font-bold tabular-nums text-foreground">{value}</span>
        )}
        {hint && <span className="mt-auto pt-1 text-xs text-muted-foreground">{hint}</span>}
      </Link>
    </Card>
  )
}
