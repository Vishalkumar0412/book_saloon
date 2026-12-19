import type { UseQueryResult } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { ErrorAlert } from './ErrorAlert'

/** Shows loading and error states, and the content once there is data. */
export function QueryView<T>({ query, children }: { query: UseQueryResult<T>; children: (data: T) => ReactNode }) {
  if (query.isPending) {
    return (
      <div role="status" aria-label="Loading" className="grid gap-3 py-2">
        {[1, 2, 3, 4].map((line) => (
          <div key={line} className="skeleton h-14 w-full" />
        ))}
      </div>
    )
  }
  return (
    // Faded while the next page or filter loads
    <div className={`grid gap-4 transition-opacity ${query.isPlaceholderData ? 'opacity-50' : ''}`}>
      <ErrorAlert error={query.error} />
      {query.isError && (
        <button type="button" className="btn btn-sm justify-self-start" onClick={() => query.refetch()}>
          Try again
        </button>
      )}
      {query.data !== undefined && children(query.data)}
    </div>
  )
}
