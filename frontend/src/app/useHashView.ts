import { useCallback, useSyncExternalStore } from 'react'
import { isViewId, type ViewId } from './navigation'

function subscribe(listener: () => void): () => void {
  window.addEventListener('hashchange', listener)
  return () => window.removeEventListener('hashchange', listener)
}

function currentView(): ViewId {
  const hash = window.location.hash.replace(/^#\/?/, '')
  return isViewId(hash) ? hash : 'dashboard'
}

/** The open view lives in the URL hash, so a reload or a shared link opens the same page. */
export function useHashView(): [ViewId, (view: ViewId) => void] {
  const view = useSyncExternalStore(subscribe, currentView, () => 'dashboard' as ViewId)
  const setView = useCallback((next: ViewId) => {
    window.location.hash = `/${next}`
  }, [])
  return [view, setView]
}
