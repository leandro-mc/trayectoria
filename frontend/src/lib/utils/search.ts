/** Lower-cased and without accents, so "diseno" finds "Diseño". */
export function normalizeText(value: string): string {
  return value.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase()
}

/** True when every word of `query` appears in at least one of the fields. An empty query matches. */
export function matchesQuery(query: string, fields: ReadonlyArray<string | null | undefined>): boolean {
  const haystack = normalizeText(fields.filter(Boolean).join(' '))
  return normalizeText(query).split(/\s+/).filter(Boolean).every((word) => haystack.includes(word))
}

/** Client-side pagination. `page` is 0-based and clamped, so removing the last item never leaves an empty page. */
export function paginateLocal<T>(items: readonly T[], page: number, size: number) {
  const totalPages = Math.max(1, Math.ceil(items.length / size))
  const current    = Math.min(Math.max(page, 0), totalPages - 1)
  return {
    content:       items.slice(current * size, (current + 1) * size),
    page:          current,
    totalPages,
    totalElements: items.length,
    last:          current === totalPages - 1,
  }
}
