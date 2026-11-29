import type { PageResponse } from '@/types/api.types'

const PAGE_SIZE = 100

/**
 * Reads every page of a paginated endpoint. For one user's own lists (applications, saved offers,
 * offers), which are small and need to be searched, filtered or charted as a whole: the API has
 * no search parameters for them, and filtering a single page would hide matches on the others.
 */
export async function fetchAllPages<T>(
  fetchPage: (params: { page: number; size: number }) => Promise<PageResponse<T>>,
): Promise<T[]> {
  const first = await fetchPage({ page: 0, size: PAGE_SIZE })
  const items = [...first.content]
  for (let page = 1; page < first.totalPages; page++) {
    items.push(...(await fetchPage({ page, size: PAGE_SIZE })).content)
  }
  return items
}
