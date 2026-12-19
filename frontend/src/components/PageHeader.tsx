import type { ReactNode } from 'react'

/** The page heading, with its buttons on the right. Also sets the browser tab title. */
export function PageHeader({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-3">
      <title>{`${title} | BookSaloon`}</title>
      <h1 className="text-2xl font-bold">{title}</h1>
      <div className="flex flex-wrap gap-2">{children}</div>
    </div>
  )
}
