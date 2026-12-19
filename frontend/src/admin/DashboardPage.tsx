import { Link } from 'react-router'
import { Card } from '../components/Card'
import { EmptyState } from '../components/EmptyState'
import { PageHeader } from '../components/PageHeader'
import { QueryView } from '../components/QueryView'
import { StatusBadge } from '../components/StatusBadge'
import { formatDateTime, recordName } from '../lib/format'
import { useAuditLogs, useDashboard } from './queries'

export function DashboardPage() {
  const activity = useAuditLogs({ page: 0, size: 6 })
  return (
    <>
      <PageHeader title="Dashboard" />
      <QueryView query={useDashboard()}>
        {({ shopsByStatus, usersByRole, suspendedUsers }) => (
          <div className="grid gap-6">
            <WaitingShops count={shopsByStatus.PENDING} />
            <div className="grid gap-6 lg:grid-cols-[2fr_3fr]">
              <Card title="Shops">
                <div className="grid flex-1 grid-cols-2 content-center gap-2">
                  <Count label="Active" value={shopsByStatus.ACTIVE} to="/shops?status=ACTIVE" />
                  <Count label="Inactive" value={shopsByStatus.INACTIVE} to="/shops?status=INACTIVE" />
                </div>
              </Card>
              <Card
                title="Users"
                action={
                  <Link to="/users?status=SUSPENDED" className="link text-sm">
                    {suspendedUsers} suspended
                  </Link>
                }
              >
                <RoleBars
                  rows={[
                    { label: 'Customers', value: usersByRole.CUSTOMER, role: 'CUSTOMER' },
                    { label: 'Shop owners', value: usersByRole.SHOP_OWNER, role: 'SHOP_OWNER' },
                    { label: 'Staff', value: usersByRole.STAFF, role: 'STAFF' },
                    { label: 'Admins', value: usersByRole.ADMIN, role: 'ADMIN' },
                  ]}
                />
              </Card>
            </div>
          </div>
        )}
      </QueryView>
      <Card
        title="Latest activity"
        action={
          <Link to="/audit-logs" className="link text-sm">
            See all
          </Link>
        }
      >
        <QueryView query={activity}>
          {({ items }) =>
            items.length === 0 ? (
              <EmptyState text="Nothing recorded yet" />
            ) : (
              <ul className="divide-y divide-base-300">
                {items.map((log) => (
                  <li key={log.id} className="flex flex-wrap items-center gap-x-3 gap-y-1 py-3">
                    <StatusBadge status={log.action} />
                    <span className="font-medium">{recordName(log.entityType)}</span>
                    <span>by {log.actor}</span>
                    <time dateTime={log.createdAt} className="w-full text-sm opacity-85 sm:ml-auto sm:w-auto">
                      {formatDateTime(log.createdAt)}
                    </time>
                  </li>
                ))}
              </ul>
            )
          }
        </QueryView>
      </Card>
    </>
  )
}

/** The one thing here that needs the admin to act. */
function WaitingShops({ count }: { count: number }) {
  const text = count === 0 ? 'No shops are waiting' : count === 1 ? '1 shop is waiting' : `${count} shops are waiting`
  return (
    <section className="relative overflow-hidden rounded-box bg-primary p-6 text-primary-content sm:p-10">
      <div className="relative z-1 grid max-w-md justify-items-start gap-6 pr-20 sm:pr-0">
        <h2 className="text-4xl leading-none font-bold sm:text-5xl">{text} for your approval</h2>
        <Link to={count ? '/shops?status=PENDING' : '/shops'} className="btn border-0 bg-neutral text-neutral-content">
          {count ? 'Review now' : 'See all shops'}
        </Link>
      </div>
      <div
        className="pole absolute -top-1/4 -right-4 h-[150%] w-20 rotate-[18deg] border-x-4 border-neutral text-[1.75rem] sm:right-20 sm:w-28 sm:text-[2.5rem]"
        aria-hidden
      />
    </section>
  )
}

function Count({ label, value, to }: { label: string; value: number; to: string }) {
  return (
    <Link to={to} className="rounded-field p-3 hover:bg-base-200">
      <div className="font-display text-5xl font-bold">{value}</div>
      <div className="mt-1">{label}</div>
    </Link>
  )
}

function RoleBars({ rows }: { rows: { label: string; value: number; role: string }[] }) {
  const highest = Math.max(1, ...rows.map((row) => row.value))
  return (
    <ul className="grid">
      {rows.map(({ label, value, role }) => (
        <li key={role}>
          <Link
            to={`/users?role=${role}`}
            className="grid grid-cols-[6.5rem_1fr_auto] items-center gap-3 rounded-field p-2 hover:bg-base-200"
          >
            <span>{label}</span>
            <span className="h-3">
              <span
                className="block h-full rounded-r bg-primary"
                style={{ width: `${(value / highest) * 100}%` }}
                aria-hidden
              />
            </span>
            <span className="min-w-8 text-right font-semibold tabular-nums">{value}</span>
          </Link>
        </li>
      ))}
    </ul>
  )
}
