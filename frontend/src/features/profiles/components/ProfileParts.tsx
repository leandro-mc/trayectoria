// Building blocks shared by the company and candidate profile pages.

import type { ReactNode } from 'react'
import Link from 'next/link'
import { ExternalLink, Pencil, type LucideIcon } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Skeleton, SkeletonLines } from '@/components/ui/skeleton'
import { displayUrl, toExternalUrl } from '@/lib/utils/url'

/** The one difference between one's own profile and how others see it. */
export function EditProfileButton({ href }: { href: string }) {
  return (
    <Button asChild variant="outline" size="sm">
      <Link href={href}>
        <Pencil />
        Editar
      </Link>
    </Button>
  )
}

/** Cover band (with the actions in its top-right corner), picture overlapping it, then name and facts. */
export function ProfileHero({ picture, children, actions }: { picture: ReactNode; children: ReactNode; actions?: ReactNode }) {
  return (
    <Card className="overflow-hidden">
      <div className="relative">
        <div aria-hidden="true" className="h-20 border-b border-brand-border bg-brand-tint-strong sm:h-24" />
        {actions && <div className="absolute right-3 top-3 flex gap-2 sm:right-4 sm:top-4">{actions}</div>}
      </div>
      <div className="flex flex-col gap-4 px-5 pb-5 sm:flex-row sm:items-start sm:px-6">
        {/* relative: stacks the picture above the (positioned) cover it overlaps. */}
        <div className="relative -mt-10 w-fit shrink-0 rounded-2xl bg-card p-1">{picture}</div>
        <div className="min-w-0 flex-1 sm:pt-3">{children}</div>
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
