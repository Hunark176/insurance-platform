import { useCallback, useEffect, useState } from 'react'
import { describeApiError } from '@/api/apiErrors'

interface RemoteData<T> {
  data: T | null
  loading: boolean
  error: string
  reload: () => void
}

/**
 * Loads data once and again whenever {@code reload} is called or the fetcher changes.
 * Pass a stable fetcher (wrap it in useCallback) so the data is not requested on every render.
 */
export function useRemoteData<T>(fetcher: () => Promise<T>, enabled = true): RemoteData<T> {
  const [data, setData] = useState<T | null>(null)
  const [loading, setLoading] = useState(enabled)
  const [error, setError] = useState('')
  const [version, setVersion] = useState(0)

  useEffect(() => {
    if (!enabled) {
      return
    }
    let active = true
    // Deferred so that no state is set synchronously inside the effect.
    const timer = window.setTimeout(() => {
      setLoading(true)
      setError('')
      fetcher()
        .then((result) => {
          if (active) setData(result)
        })
        .catch((failure: unknown) => {
          if (active) setError(describeApiError(failure))
        })
        .finally(() => {
          if (active) setLoading(false)
        })
    }, 0)
    return () => {
      active = false
      window.clearTimeout(timer)
    }
  }, [fetcher, enabled, version])

  const reload = useCallback(() => setVersion((current) => current + 1), [])

  return { data, loading, error, reload }
}
