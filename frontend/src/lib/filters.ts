import { useSearchParams } from 'react-router'

/** List filters kept in the URL, so reload, back and shared links work. */
export function useFilters() {
  const [params, setParams] = useSearchParams()
  return {
    page: Math.max(0, Number.parseInt(params.get('page') ?? '0') || 0),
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
  }
}
