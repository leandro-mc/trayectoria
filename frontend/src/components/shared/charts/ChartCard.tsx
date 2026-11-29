import type { ReactNode } from 'react'
import { Card } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { cn } from '@/lib/utils'

interface ChartCardProps {
  title:        string
  description?: string
  loading?:     boolean
  /** Shown instead of the chart when there is nothing to plot. */
  emptyText?:   string
  isEmpty?:     boolean
  /** Same data as the chart, as rows, for screen readers. */
  table:        { head: [string, string]; rows: ReadonlyArray<[string, string | number]> }
  className?:   string
  children:     ReactNode
}

/** Frame of every dashboard chart: title, loading and empty states, and a text alternative. */
export function ChartCard({ title, description, loading, emptyText, isEmpty, table, className, children }: ChartCardProps) {
  return (
    <Card padding="md" className={cn('relative flex min-w-0 flex-col', className)}>
      <h2 className="text-sm font-semibold text-foreground">{title}</h2>
      {description && <p className="mt-0.5 text-xs text-muted-foreground">{description}</p>}

      <div className="mt-4 flex-1">
        {loading ? (
          <Skeleton className="h-44 w-full rounded-lg" />
        ) : isEmpty ? (
          <p className="flex h-44 items-center justify-center text-center text-sm text-muted-foreground">{emptyText}</p>
        ) : (
          <>
            {children}
            {/* The wrapper is what gets hidden: sr-only on the table itself would not clip its caption. */}
            <div className="sr-only">
              <table>
                <caption>{title}</caption>
                <thead>
                  <tr><th scope="col">{table.head[0]}</th><th scope="col">{table.head[1]}</th></tr>
                </thead>
                <tbody>
                  {table.rows.map(([label, value]) => (
                    <tr key={label}><th scope="row">{label}</th><td>{value}</td></tr>
                  ))}
                </tbody>
              </table>
            </div>
          </>
        )}
      </div>
    </Card>
  )
}

/** Bubble shown over a mark on hover or keyboard focus. The parent needs `group relative`. */
export function ChartTooltip({ children, className }: { children: ReactNode; className?: string }) {
  return (
    <span
      role="presentation"
      className={cn(
        'pointer-events-none absolute z-10 w-max max-w-52 rounded-lg border border-border bg-popover px-2.5 py-1.5 text-xs text-popover-foreground opacity-0 shadow-card-hover transition-opacity group-hover:opacity-100 group-focus-visible:opacity-100',
        className,
      )}
    >
      {children}
    </span>
  )
}
