import { humanize } from '../lib/format'

const COLORS: Record<string, string> = {
  ACTIVE: 'status-success',
  CREATED: 'status-success',
  SUCCESS: 'status-success',
  PENDING: 'status-warning',
  SUSPENDED: 'status-warning',
  DELETED: 'status-error',
  FAILED: 'status-error',
  UPDATED: 'status-info',
}

/** The color is only on the dot, so the text stays readable in every theme. */
export function StatusBadge({ status }: { status: string }) {
  return (
    <span className="inline-flex items-center gap-1.5 rounded-full border border-base-300 px-2.5 py-0.5 text-xs font-medium whitespace-nowrap">
      <span className={`status ${COLORS[status] ?? ''}`} aria-hidden />
      {humanize(status)}
    </span>
  )
}
