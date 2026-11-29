// Building blocks shared by the company and candidate profile pages.

import type { ReactNode } from 'react'
import { useRouter } from 'next/navigation'
import { ExternalLink, type LucideIcon } from 'lucide-react'
import { BackButton } from '@/components/shared/layout/BackButton'
import { Card } from '@/components/ui/card'
import { Skeleton, SkeletonLines } from '@/components/ui/skeleton'
import { displayUrl, toExternalUrl } from '@/lib/utils/url'

export function ProfileBack() {
  const router = useRouter()
  return <BackButton onClick={() => router.back()}>Volver</BackButton>
}

/** Cover band, picture overlapping it, then name and facts. */
export function ProfileHero({ picture, children, actions }: { picture: ReactNode; children: ReactNode; actions?: ReactNode }) {
  return (
    <Card className="overflow-hidden">
      <div aria-hidden="true" className="h-20 border-b border-brand-border bg-brand-tint-strong sm:h-24" />
      <div className="flex flex-col gap-4 px-5 pb-5 sm:flex-row sm:items-start sm:px-6">
        <div className="-mt-10 w-fit shrink-0 rounded-2xl bg-card p-1">{picture}</div>
        <div className="min-w-0 flex-1 sm:pt-3">{children}</div>
        {actions && <div className="flex shrink-0 flex-wrap gap-2 sm:pt-3">{actions}</div>}
      </div>
    </Card>
  )
}

export function ProfileFact({ icon: Icon, children }: { icon: LucideIcon; children: ReactNode }) {
  return (
    <span className="inline-flex min-w-0 items-center gap-1.5 text-sm text-muted-foreground">
      <Icon className="size-3.5 shrink-0" aria-hidden="true" />
      {children}
    </span>
  )
}

export function ProfileCard({ title, children }: { title: string; children: ReactNode }) {
  return (
    <Card padding="lg">
      <h2 className="mb-3 text-base font-semibold text-foreground">{title}</h2>
      {children}
    </Card>
  )
}

/** A user-provided link; nothing is rendered unless it is a safe web address. */
export function ProfileLink({ url, label }: { url: string | null; label?: string }) {
  const href = toExternalUrl(url)
  if (!href) return null
  return (
    <a
      href={href}
      target="_blank"
      rel="noopener noreferrer"
      className="inline-flex min-w-0 items-center gap-1.5 text-sm font-medium text-brand-text hover:underline"
    >
      <ExternalLink className="size-3.5 shrink-0" aria-hidden="true" />
      <span className="truncate">{label ?? displayUrl(href)}</span>
    </a>
  )
}

export function ProfileSkeleton() {
  return (
    <div className="space-y-4">
      <Skeleton className="h-44 w-full rounded-xl" />
      <SkeletonLines count={6} />
    </div>
  )
}
