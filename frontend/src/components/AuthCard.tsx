import type { ReactNode } from 'react'
import { Logo } from './Logo'
import { ThemeControls } from './ThemeControls'

/** The login pages: a barber pole on one side, the form on the other. */
export function AuthCard({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="grid min-h-dvh grid-rows-[9rem_1fr] bg-base-100 lg:grid-cols-2 lg:grid-rows-1">
      <div className="relative overflow-hidden bg-neutral p-6 text-neutral-content lg:p-10">
        <Logo />
        <div
          className="pole absolute -top-1/4 right-8 h-[150%] w-20 rotate-[18deg] text-[2rem] lg:right-1/4 lg:w-60 lg:text-[5.5rem]"
          aria-hidden
        />
      </div>
      <main className="relative grid place-items-center p-6 pt-16">
        <div className="absolute top-3 right-3">
          <ThemeControls />
        </div>
        <div className="grid w-full max-w-sm gap-5 self-start lg:self-center">
          <h1 className="text-4xl font-bold">{title}</h1>
          {children}
        </div>
      </main>
    </div>
  )
}
