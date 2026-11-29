// Pure functions that turn lists from the API into chart rows.

import { addWeeks, format, isValid, parseISO, startOfWeek } from 'date-fns'
import { es } from 'date-fns/locale'
import { APPLICATION_STATUS_LABELS } from '@/config/constants'
import type { ApplicationStatus } from '@/types/global.types'
import type { SkillResponse } from '@/types/api.types'

const STATUS_ORDER: readonly ApplicationStatus[] = ['PENDING', 'VIEWED', 'IN_REVIEW', 'ACCEPTED', 'REJECTED']

export const percent = (part: number, total: number) => (total === 0 ? 0 : Math.round((part / total) * 100))

export const plural = (n: number, one: string, many: string) => `${n} ${n === 1 ? one : many}`

export function countByStatus(applications: ReadonlyArray<{ status: ApplicationStatus }>) {
  return STATUS_ORDER.map((status) => {
    const value = applications.filter((a) => a.status === status).length
    const label = APPLICATION_STATUS_LABELS[status]
    return {
      key: status,
      label,
      value,
      tooltip: `${label}: ${plural(value, 'postulación', 'postulaciones')} (${percent(value, applications.length)}%)`,
    }
  })
}

/** Applications per week (Monday to Sunday) for the last `weeks` weeks, oldest first. */
export function countByWeek(applications: ReadonlyArray<{ appliedAt: string }>, weeks = 8, now = new Date()) {
  const current = startOfWeek(now, { weekStartsOn: 1 })
  const dates   = applications.map((a) => parseISO(a.appliedAt)).filter(isValid)

  return Array.from({ length: weeks }, (_, i) => {
    const start = addWeeks(current, i - weeks + 1)
    const end   = addWeeks(start, 1)
    const value = dates.filter((d) => d >= start && d < end).length
    const label = format(start, 'd MMM', { locale: es })
    return {
      key: start.toISOString(),
      label,
      value,
      tooltip: `Semana del ${label}: ${plural(value, 'postulación', 'postulaciones')}`,
    }
  })
}

/** The skills most requested across `offers`, marking the ones in `ownIds`. */
export function topSkills(
  offers: ReadonlyArray<{ skills: SkillResponse[] }>,
  ownIds: ReadonlySet<number>,
  limit = 8,
) {
  const counts = new Map<number, { name: string; value: number }>()
  for (const offer of offers) {
    for (const { id, name } of offer.skills) {
      counts.set(id, { name, value: (counts.get(id)?.value ?? 0) + 1 })
    }
  }

  return [...counts]
    .sort(([, a], [, b]) => b.value - a.value || a.name.localeCompare(b.name, 'es'))
    .slice(0, limit)
    .map(([id, { name, value }]) => {
      const owned = ownIds.has(id)
      return {
        key: String(id),
        label: name,
        value,
        checked: owned,
        muted: !owned,
        tooltip: `${name}: pedida en ${plural(value, 'oferta', 'ofertas')}. ${owned ? 'Está en tu perfil.' : 'No está en tu perfil.'}`,
      }
    })
}
