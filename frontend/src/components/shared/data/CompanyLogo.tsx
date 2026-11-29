import { cn } from '@/lib/utils'
import { resolveImageUrl } from '@/lib/utils/url'

/**
 * A company's logo next to its name, shown whole whatever its proportions. Decorative: the name
 * beside it already says which company it is.
 */
export function CompanyLogo({ imageUrl, className }: { imageUrl: string; className?: string }) {
  return (
    // Plain <img>, as in Avatar: the picture's host varies by environment.
    // eslint-disable-next-line @next/next/no-img-element
    <img
      src={resolveImageUrl(imageUrl)}
      alt=""
      loading="lazy"
      className={cn('size-11 shrink-0 rounded-lg border border-border bg-logo-surface object-contain', className)}
    />
  )
}
