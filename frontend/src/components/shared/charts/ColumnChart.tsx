import { cn } from '@/lib/utils'
import { ChartTooltip } from './ChartCard'

export interface ColumnItem {
  key:     string
  label:   string
  value:   number
  tooltip: string
}

/** Vertical columns over time, oldest first. Only the peak and the latest period carry a number. */
export function ColumnChart({ items }: { items: readonly ColumnItem[] }) {
  const max  = Math.max(1, ...items.map((i) => i.value))
  const peak = items.findIndex((i) => i.value === max)
  const last = items.length - 1

  return (
    <div>
      <div className="flex h-36 items-end gap-0.5 border-b border-border pt-5">
        {items.map((item, index) => (
          <div
            key={item.key}
            tabIndex={0}
            aria-label={item.tooltip}
            className="group relative flex h-full min-w-0 flex-1 flex-col items-center justify-end rounded-t-md outline-none hover:bg-hover focus-visible:ring-[3px] focus-visible:ring-ring/50"
          >
            <span
              aria-hidden="true"
              className="relative block w-full max-w-6 shrink-0 rounded-t bg-primary"
              style={{ height: `${(item.value / max) * 100}%` }}
            >
              {/* Floats over the bar: inside the column's flex box it would squeeze the bar. */}
              {item.value > 0 && (index === peak || index === last) && (
                <span className="absolute bottom-full left-1/2 mb-1 -translate-x-1/2 text-xs font-semibold tabular-nums text-foreground">
                  {item.value}
                </span>
              )}
            </span>
            <ChartTooltip
              className={cn(
                'bottom-full mb-1',
                // Keep the bubble inside the card at both ends.
                index < 2 ? 'left-0' : index > last - 2 ? 'right-0' : 'left-1/2 -translate-x-1/2',
              )}
            >
              {item.tooltip}
            </ChartTooltip>
          </div>
        ))}
      </div>
      <div className="mt-1.5 flex gap-0.5" aria-hidden="true">
        {items.map((item, index) => (
          <span
            key={item.key}
            // Every other label on narrow screens, always keeping the latest one.
            className={cn(
              'min-w-0 flex-1 whitespace-nowrap text-center text-[10px] text-muted-foreground',
              (last - index) % 2 === 1 && 'invisible sm:visible',
            )}
          >
            {item.label}
          </span>
        ))}
      </div>
    </div>
  )
}
