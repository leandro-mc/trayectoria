import Link from 'next/link'
import { Check } from 'lucide-react'
import { cn } from '@/lib/utils'
import { ChartTooltip } from './ChartCard'

export interface BarItem {
  key:     string
  label:   string
  value:   number
  tooltip: string
  /** Grey bar: the item is context, not the point being highlighted. */
  muted?:  boolean
  /** Tick before the label, so a highlighted item never depends on colour alone. */
  checked?: boolean
  href?:   string
}

/** Horizontal bars with the value at the end of each; best for named categories. */
export function BarList({ items }: { items: readonly BarItem[] }) {
  const max = Math.max(1, ...items.map((i) => i.value))

  return (
    <ul className="space-y-1">
      {items.map((item) => {
        const row = (
          <>
            <span className="flex w-[38%] shrink-0 items-center gap-1 text-xs text-body sm:w-36">
              {item.checked && <Check className="size-3 shrink-0 text-brand-text" aria-hidden="true" />}
              <span className="truncate">{item.label}</span>
            </span>
            <span className="flex min-w-0 flex-1 items-center gap-2" aria-hidden="true">
              <span className="min-w-0 flex-1">
                <span
                  className={cn('block h-3.5 rounded-r', item.value === 0 ? 'bg-border' : item.muted ? 'bg-subtle' : 'bg-primary')}
                  // A zero keeps a grey baseline tick, so the row still reads as a bar.
                  style={{ width: item.value === 0 ? '2px' : `${(item.value / max) * 100}%` }}
                />
              </span>
              <span className="w-6 shrink-0 text-right text-xs font-semibold tabular-nums text-foreground">{item.value}</span>
            </span>
            <ChartTooltip className="bottom-full left-1/2 -translate-x-1/2">{item.tooltip}</ChartTooltip>
          </>
        )
        const box = 'group relative flex items-center gap-3 rounded-md px-1.5 py-1.5 outline-none hover:bg-hover focus-visible:ring-[3px] focus-visible:ring-ring/50'

        return (
          <li key={item.key}>
            {item.href ? (
              <Link href={item.href} aria-label={item.tooltip} className={box}>{row}</Link>
            ) : (
              <div tabIndex={0} aria-label={item.tooltip} className={box}>{row}</div>
            )}
          </li>
        )
      })}
    </ul>
  )
}
