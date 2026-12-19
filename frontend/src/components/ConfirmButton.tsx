import { useState } from 'react'
import { type Change, useChange } from '../admin/queries'
import { ErrorAlert } from './ErrorAlert'
import { Modal } from './Modal'

interface ConfirmButtonProps {
  label: string
  /** Asked before doing it, e.g. "Delete this shop?". */
  question: string
  detail: string
  change: Change
  className?: string
}

/** A button for an action that should not happen by accident. */
export function ConfirmButton({ label, question, detail, change, className = 'btn btn-sm' }: ConfirmButtonProps) {
  const [asking, setAsking] = useState(false)
  const mutation = useChange()
  return (
    <>
      <button type="button" className={className} onClick={() => setAsking(true)}>
        {label}
      </button>
      {asking && (
        <Modal
          title={question}
          onClose={() => {
            setAsking(false)
            mutation.reset()
          }}
        >
          <p>{detail}</p>
          <ErrorAlert error={mutation.error} />
          <button
            type="button"
            className="btn btn-error"
            disabled={mutation.isPending}
            onClick={() => mutation.mutate(change, { onSuccess: () => setAsking(false) })}
          >
            {mutation.isPending && <span className="loading loading-spinner loading-sm" />}
            {label}
          </button>
        </Modal>
      )}
    </>
  )
}
