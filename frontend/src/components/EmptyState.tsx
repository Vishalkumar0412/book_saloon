import type { ReactNode } from 'react'

/** What a list shows instead of rows. The children are what to do next. */
export function EmptyState({ text, children }: { text: string; children?: ReactNode }) {
  return (
    <div className="grid justify-items-center gap-4 px-4 py-12 text-center">
      <span className="pole h-20 w-8 rotate-12 text-[0.8rem]" aria-hidden />
      <p className="text-lg font-medium">{text}</p>
      {children}
    </div>
  )
}
