interface PageLike<T> {
  content: T[]
  totalPages: number
}

/**
 * Reads consecutive pages of a list endpoint (at most {@code maxPages}) and returns all rows,
 * for overviews that need totals but have no dedicated statistics endpoint.
 */
export async function fetchAllPages<T>(
  fetchPage: (page: number) => Promise<PageLike<T>>,
  maxPages = 5,
): Promise<T[]> {
  const first = await fetchPage(0)
  const pages = Math.min(first.totalPages, maxPages)
  const rest = await Promise.all(
    Array.from({ length: Math.max(pages - 1, 0) }, (_, index) => fetchPage(index + 1)),
  )
  return [first, ...rest].flatMap((page) => page.content)
}
