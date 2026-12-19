import { Link } from 'react-router'
import { Card } from '../components/Card'
import { PageHeader } from '../components/PageHeader'
import { QueryView } from '../components/QueryView'
import { useDashboard } from './queries'

export function DashboardPage() {
  return (
    <>
      <PageHeader title="Dashboard" />
      <QueryView query={useDashboard()}>
        {({ shopsByStatus, usersByRole, suspendedUsers }) => (
          <>
            <Card title="Shops">
              <div className="grid grid-cols-2 gap-4 sm:grid-cols-3">
                <Count label="Waiting for approval" value={shopsByStatus.PENDING} to="/shops?status=PENDING" />
                <Count label="Active" value={shopsByStatus.ACTIVE} to="/shops?status=ACTIVE" />
                <Count label="Inactive" value={shopsByStatus.INACTIVE} to="/shops?status=INACTIVE" />
              </div>
            </Card>
            <Card title="Users">
              <div className="grid grid-cols-2 gap-4 sm:grid-cols-3">
                <Count label="Shop owners" value={usersByRole.SHOP_OWNER} to="/users?role=SHOP_OWNER" />
                <Count label="Staff" value={usersByRole.STAFF} to="/users?role=STAFF" />
                <Count label="Customers" value={usersByRole.CUSTOMER} to="/users?role=CUSTOMER" />
                <Count label="Admins" value={usersByRole.ADMIN} to="/users?role=ADMIN" />
                <Count label="Suspended" value={suspendedUsers} to="/users?status=SUSPENDED" />
              </div>
            </Card>
          </>
        )}
      </QueryView>
    </>
  )
}

function Count({ label, value, to }: { label: string; value: number; to: string }) {
  return (
    <Link to={to} className="rounded-box p-3 hover:bg-base-200">
      <div className="text-3xl font-bold tabular-nums">{value}</div>
      <div className="text-sm">{label}</div>
    </Link>
  )
}
