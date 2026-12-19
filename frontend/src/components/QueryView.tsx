import type { UseQueryResult } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { ErrorAlert } from './ErrorAlert'

/** Shows loading and error states, and the content once there is data. */
export function QueryView<T>({ query, children }: { query: UseQueryResult<T>; children: (data: T) => ReactNode }) {
  if (query.isPending) {
    return (
      <div className="grid place-items-center p-12">
        <span className="loading loading-spinner loading-lg" role="status" aria-label="Loading" />
      </div>
    )
  }
  return (
    <div className="grid gap-4">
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
