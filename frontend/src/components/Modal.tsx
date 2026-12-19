import { type ReactNode, useEffect, useId, useRef } from 'react'

interface ModalProps {
  title: string
  onClose: () => void
  closeLabel?: string
  className?: string
  children: ReactNode
}

/** Open for as long as it is rendered. Esc, the close button and clicking outside call onClose. */
export function Modal({ title, onClose, closeLabel = 'Cancel', className = '', children }: ModalProps) {
  const ref = useRef<HTMLDialogElement>(null)
  const titleId = useId()
  useEffect(() => {
    if (!ref.current?.open) ref.current?.showModal()
  }, [])
  return (
    <dialog
      ref={ref}
      className="modal modal-bottom text-base-content sm:modal-middle"
      aria-labelledby={titleId}
      onClose={onClose}
    >
      <div className={`modal-box grid gap-4 ${className}`}>
        <h2 id={titleId} className="text-xl font-bold">
          {title}
        </h2>
        {children}
        <button type="button" className="btn btn-ghost" onClick={() => ref.current?.close()}>
          {closeLabel}
        </button>
      </div>
      <form method="dialog" className="modal-backdrop">
        <button tabIndex={-1}>Close</button>
      </form>
    </dialog>
  )
}
