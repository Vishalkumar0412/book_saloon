import type { ReactNode } from 'react'

export function Card({ title, action, children }: { title?: string; action?: ReactNode; children: ReactNode }) {
  return (
    <section className="card bg-base-100 shadow-sm">
      <div className="card-body">
        {title && (
          <div className="flex items-center justify-between gap-2">
            <h2 className="card-title text-base">{title}</h2>
            {action}
          </div>
        )}
        {children}
      </div>
    </section>
  )
}
