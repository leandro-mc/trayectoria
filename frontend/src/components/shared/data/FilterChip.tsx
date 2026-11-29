import type { ReactNode } from 'react'
import { cn } from '@/lib/utils'

interface FilterChipProps {
  active:   boolean
  onClick:  () => void
  children: ReactNode
}

/**
 * One line of chips that scrolls sideways when they do not fit. The bottom padding is the
 * scrollbar's own lane: overlay scrollbars (Windows, macOS) are drawn over the content on
 * hover, and without it they cover the chips.
 */
export function FilterChipRow({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div role="group" aria-label={label} className="flex items-center gap-1.5 overflow-x-auto pb-3.5 pt-0.5">
      {children}
    </div>
  )
}

/** Toggle pill for filters and status tabs. aria-pressed tells a screen reader which one is on. */
export function FilterChip({ active, onClick, children }: FilterChipProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={active}
      className={cn(
        'shrink-0 whitespace-nowrap rounded-full border px-2.5 py-1 text-xs font-medium transition-colors',
        active
          ? 'border-primary bg-primary text-primary-foreground'
          : 'border-input bg-card text-body hover:border-brand-border',
      )}
    >
      {children}
    </button>
  )
}
