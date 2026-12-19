import { useState } from 'react'
import { type Change, useChange } from '../admin/queries'
import { ErrorAlert } from './ErrorAlert'
import { Modal } from './Modal'

interface Action {
  label: string
  /** Asked before doing it, e.g. "Delete this shop?". */
  question: string
  detail: string
  change: Change
}

/** A button for an action that should not happen by accident. */
export function ConfirmButton({ className = 'btn btn-sm', ...action }: Action & { className?: string }) {
  // A copy, because the action can turn into its opposite (suspend, activate) while the dialog is still open
  const [asking, setAsking] = useState<Action | null>(null)
  const mutation = useChange()
  return (
    <>
      <button type="button" className={className} onClick={() => setAsking(action)}>
        {action.label}
      </button>
      {asking && (
        <Modal
          title={asking.question}
          onClose={() => {
            setAsking(null)
            mutation.reset()
          }}
        >
          <p>{asking.detail}</p>
          <ErrorAlert error={mutation.error} />
          <button
            type="button"
            className="btn btn-error"
            disabled={mutation.isPending}
            onClick={() => mutation.mutate(asking.change, { onSuccess: () => setAsking(null) })}
          >
            {mutation.isPending && <span className="loading loading-spinner loading-sm" />}
            {asking.label}
          </button>
        </Modal>
      )}
    </>
  )
}
