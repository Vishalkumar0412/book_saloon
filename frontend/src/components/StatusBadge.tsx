import { humanize } from '../lib/format'

const COLORS: Record<string, string> = {
  ACTIVE: 'badge-success',
  CREATED: 'badge-success',
  SUCCESS: 'badge-success',
  FAILED: 'badge-error',
  PENDING: 'badge-warning',
  SUSPENDED: 'badge-warning',
  DELETED: 'badge-error',
  UPDATED: 'badge-info',
}

export function StatusBadge({ status }: { status: string }) {
  return <span className={`badge badge-sm whitespace-nowrap ${COLORS[status] ?? 'badge-ghost'}`}>{humanize(status)}</span>
}
