import { ArrowLeft } from 'lucide-react'
import type { ReactNode } from 'react'
import { Link } from 'react-router'

interface PageHeaderProps {
  title: string
  /** The list this page belongs to. */
  back?: { to: string; label: string }
  /** Buttons, shown on the right. */
  children?: ReactNode
}

/** The page heading. Also sets the browser tab title. */
export function PageHeader({ title, back, children }: PageHeaderProps) {
  return (
    <div className="flex flex-wrap items-end justify-between gap-3">
      <title>{`${title} | BookSaloon`}</title>
      <div className="min-w-0">
        {back && (
          <Link to={back.to} className="mb-1 inline-flex items-center gap-1 text-sm link-hover">
            <ArrowLeft className="size-4" />
            {back.label}
          </Link>
        )}
        <h1 className="text-3xl leading-tight font-bold break-words">{title}</h1>
      </div>
      <div className="flex flex-wrap gap-2">{children}</div>
    </div>
  )
}
