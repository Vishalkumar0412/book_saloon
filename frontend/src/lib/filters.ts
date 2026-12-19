import { useState } from 'react'
import { useSearchParams } from 'react-router'

/** List filters kept in the URL, so reload, back and shared links work. */
export function useFilters() {
  const [params, setParams] = useSearchParams()
  const [resets, setResets] = useState(0)
  return {
    page: Math.max(0, Number.parseInt(params.get('page') ?? '0') || 0),
    /** Whether anything other than the page is set. */
    active: [...params.keys()].some((name) => name !== 'page'),
    /** Use as the key of the search box, so clear() empties it too. */
    resets,
    // The URL changes a moment after resets does, so it cannot be used once something was cleared
    initialSearch: resets ? '' : (params.get('search') ?? ''),
    get: (name: string) => params.get(name) ?? '',
    set: (name: string, value: string) =>
      setParams(
        (previous) => {
          const next = new URLSearchParams(previous)
          if (value) next.set(name, value)
          else next.delete(name)
          // A new filter starts again from the first page
          if (name !== 'page') next.delete('page')
          return next
        },
        { replace: true },
      ),
    clear: () => {
      setParams({}, { replace: true })
      setResets((count) => count + 1)
    },
  }
}
