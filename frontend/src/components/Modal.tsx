import { type ReactNode, useEffect, useId, useRef } from 'react'

/** Open for as long as it is rendered. Esc, Cancel and clicking outside call onClose. */
export function Modal({ title, onClose, children }: { title: string; onClose: () => void; children: ReactNode }) {
  const ref = useRef<HTMLDialogElement>(null)
  const titleId = useId()
  useEffect(() => {
    if (!ref.current?.open) ref.current?.showModal()
  }, [])
  return (
    <dialog ref={ref} className="modal" aria-labelledby={titleId} onClose={onClose}>
      <div className="modal-box grid gap-4">
        <h2 id={titleId} className="text-lg font-bold">
          {title}
        </h2>
        {children}
        <button type="button" className="btn btn-ghost" onClick={() => ref.current?.close()}>
          Cancel
        </button>
      </div>
      <form method="dialog" className="modal-backdrop">
        <button tabIndex={-1}>Close</button>
      </form>
    </dialog>
  )
}
