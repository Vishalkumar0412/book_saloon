import type { ReactNode } from 'react'

export function Card({ title, action, children }: { title?: string; action?: ReactNode; children: ReactNode }) {
  return (
    <section className="card border border-base-300 bg-base-100">
      <div className="card-body p-4 sm:p-6">
        {title && (
          <div className="mb-1 flex items-center justify-between gap-2">
            <h2 className="card-title text-lg">{title}</h2>
            {action}
          </div>
        )}
        {children}
      </div>
    </section>
  )
}
