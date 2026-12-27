import { describe, expect, it, vi } from 'vitest'
import { fetchAllPages } from './fetchAll'

describe('fetchAllPages', () => {
  it('reads all pages and joins the rows', async () => {
    const fetchPage = vi.fn(async (page: number) => ({
      content: [page * 2, page * 2 + 1],
      totalPages: 3,
    }))

    expect(await fetchAllPages(fetchPage)).toEqual([0, 1, 2, 3, 4, 5])
    expect(fetchPage).toHaveBeenCalledTimes(3)
  })

  it('stops at the page limit', async () => {
    const fetchPage = vi.fn(async (page: number) => ({ content: [page], totalPages: 50 }))

    expect(await fetchAllPages(fetchPage, 2)).toEqual([0, 1])
  })

  it('reads a single page once', async () => {
    const fetchPage = vi.fn(async () => ({ content: ['a'], totalPages: 1 }))

    expect(await fetchAllPages(fetchPage)).toEqual(['a'])
    expect(fetchPage).toHaveBeenCalledTimes(1)
  })

  it('handles an empty list', async () => {
    expect(await fetchAllPages(async () => ({ content: [], totalPages: 0 }))).toEqual([])
  })
})
