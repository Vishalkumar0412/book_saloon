import { useSyncExternalStore } from 'react'

interface Toast {
  id: number
  text: string
  isError: boolean
}

let toasts: Toast[] = []
let nextId = 0
const listeners = new Set<() => void>()

/** Shows a short message in the corner for a few seconds. */
export function showToast(text: string, isError = false) {
  const id = nextId++
  update([...toasts, { id, text, isError }])
  setTimeout(() => update(toasts.filter((toast) => toast.id !== id)), isError ? 7000 : 3500)
}

export const useToasts = () => useSyncExternalStore(subscribe, () => toasts)

function update(next: Toast[]) {
  toasts = next
  listeners.forEach((listener) => listener())
}

function subscribe(listener: () => void) {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}
