import type { ReactNode } from 'react'

/** The centred card used by the login pages. */
export function AuthCard({ title, children }: { title: string; children: ReactNode }) {
  return (
    <main className="grid min-h-dvh place-items-center bg-base-200 p-4">
      <div className="w-full max-w-sm">
        <p className="mb-6 text-center text-2xl font-bold text-primary">BookSaloon</p>
        <div className="card bg-base-100 shadow-sm">
          <div className="card-body gap-4">
            <h1 className="card-title">{title}</h1>
            {children}
          </div>
        </div>
      </div>
    </main>
  )
}
