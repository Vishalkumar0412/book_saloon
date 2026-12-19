import type { ReactNode } from 'react'
import { type Change, useChange } from '../admin/queries'
import { showToast } from '../lib/toast'

/** Makes a change with one click. For anything that cannot be undone, use ConfirmButton. */
export function ChangeButton({
  change,
  className,
  children,
}: {
  change: Change
  className: string
  children: ReactNode
}) {
  const mutation = useChange()
  return (
    <button
      type="button"
      className={className}
      disabled={mutation.isPending}
      onClick={() => mutation.mutate(change, { onError: (error) => showToast(error.message, true) })}
    >
      {mutation.isPending && <span className="loading loading-spinner loading-xs" />}
      {children}
    </button>
  )
}
