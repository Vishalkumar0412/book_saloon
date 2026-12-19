import { CircleAlert, CircleCheck } from 'lucide-react'
import { useToasts } from '../lib/toast'

export function Toaster() {
  return (
    <div role="status" className="pointer-events-none toast toast-center toast-top z-50 w-max max-w-full">
      {useToasts().map(({ id, text, isError }) => (
        <div key={id} className="alert border-0 bg-neutral text-neutral-content shadow-lg">
          {isError ? <CircleAlert className="size-5 text-error" /> : <CircleCheck className="size-5 text-success" />}
          <span className="whitespace-normal">{text}</span>
        </div>
      ))}
    </div>
  )
}
