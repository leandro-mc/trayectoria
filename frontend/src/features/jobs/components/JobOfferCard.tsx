'use client'

import type { ReactNode } from 'react'
import { MapPin, Clock, Wifi, Building } from 'lucide-react'
import { WORK_MODE_LABELS, JOB_TYPE_LABELS } from '@/config/constants'
import { formatRelativeDate } from '@/lib/utils/date'
import type { JobOfferSummaryResponse } from '../types/jobs.types'
import { cn } from '@/lib/utils'
import { CompanyLogo } from '@/components/shared/data/CompanyLogo'

const WORK_MODE_ICONS = {
  REMOTE:  <Wifi      className="w-3 h-3" />,
  HYBRID:  <Building  className="w-3 h-3" />,
  ON_SITE: <Building  className="w-3 h-3" />,
} as const

const WORK_MODE_COLORS: Record<string, string> = {
  REMOTE:  'bg-brand-tint text-brand-text',
  HYBRID:  'bg-warning-tint text-warning-text',
  ON_SITE: 'bg-muted text-body',
}

interface JobOfferCardProps {
  offer:     JobOfferSummaryResponse
  selected?: boolean
  onClick?:  () => void
  // Optional slot for extra action buttons (save, unsave, etc.)
  actions?:  ReactNode
}

export function JobOfferCard({
  offer,
  selected = false,
  onClick,
  actions,
}: JobOfferCardProps) {
  return (
    <div
      onClick={onClick}
      role={onClick ? 'button' : undefined}
      tabIndex={onClick ? 0 : undefined}
      onKeyDown={onClick ? (e) => e.key === 'Enter' && onClick() : undefined}
      className={cn(
        'group relative flex flex-col gap-3 p-4 rounded-xl border transition-all duration-150',
        onClick ? 'cursor-pointer' : '',
        selected
          ? 'border-primary bg-brand-tint shadow-md'
          : 'border-border bg-card shadow-card hover:shadow-card-hover hover:border-faint',
      )}
    >
      {/* Header */}
      <div className="flex items-start gap-3">
        {offer.companyLogoUrl && <CompanyLogo imageUrl={offer.companyLogoUrl} />}

        <div className="flex-1 min-w-0">
          <p className={cn(
            'text-sm font-semibold truncate',
            selected
              ? 'text-brand-text'
              : 'text-foreground',
          )}>
            {offer.title}
          </p>
          <p className="text-xs text-muted-foreground truncate mt-0.5">
            {offer.companyName ?? 'Empresa'}
          </p>
        </div>

        {/* Selected indicator */}
        {selected && (
          <span className="w-2 h-2 rounded-full bg-primary shrink-0 mt-1.5" />
        )}
      </div>

      {/* Meta row */}
      <div className="flex flex-wrap items-center gap-2">
        {offer.location && (
          <span className="inline-flex items-center gap-1 text-xs text-subtle">
            <MapPin className="w-3 h-3" />
            {offer.location}
          </span>
        )}

        {offer.workMode && (
          <span className={cn(
            'inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-xs font-medium',
            WORK_MODE_COLORS[offer.workMode],
          )}>
            {WORK_MODE_ICONS[offer.workMode as keyof typeof WORK_MODE_ICONS]}
            {WORK_MODE_LABELS[offer.workMode]}
          </span>
        )}

        {offer.jobType && (
          <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-xs font-medium bg-muted text-muted-foreground">
            <Clock className="w-3 h-3" />
            {JOB_TYPE_LABELS[offer.jobType]}
          </span>
        )}
      </div>

      {/* Skills */}
      {offer.skills.length > 0 && (
        <div className="flex flex-wrap gap-1.5">
          {offer.skills.slice(0, 4).map((skill) => (
            <span
              key={skill.id}
              className="px-2 py-0.5 rounded-md bg-muted text-xs text-body"
            >
              {skill.name}
            </span>
          ))}
          {offer.skills.length > 4 && (
            <span className="px-2 py-0.5 rounded-md bg-muted text-xs text-muted-foreground">
              +{offer.skills.length - 4}
            </span>
          )}
        </div>
      )}

      {/* Footer */}
      <div className="flex items-center justify-between gap-2 mt-auto pt-1">
        <span className="text-xs text-subtle">
          {formatRelativeDate(offer.createdAt)}
        </span>

        {actions && (
          <div
            className="flex items-center gap-1.5"
            onClick={(e) => e.stopPropagation()} // don't trigger card onClick
          >
            {actions}
          </div>
        )}
      </div>
    </div>
  )
}

