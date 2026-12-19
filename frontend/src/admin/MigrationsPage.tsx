import { Card } from '../components/Card'
import { PageHeader } from '../components/PageHeader'
import { QueryView } from '../components/QueryView'
import { StatusBadge } from '../components/StatusBadge'
import { formatDateTime } from '../lib/format'
import { useMigrations } from './queries'

/** The database changes made by Flyway when the backend starts. */
export function MigrationsPage() {
  const migrations = useMigrations()
  return (
    <>
      <PageHeader title="Migrations">
        <button type="button" className="btn" disabled={migrations.isFetching} onClick={() => migrations.refetch()}>
          Refresh
        </button>
      </PageHeader>
      <Card>
        <QueryView query={migrations}>
          {(items) => (
            <div className="overflow-x-auto">
              <table className="table">
                <thead>
                  <tr>
                    <th>Version</th>
                    <th>Migration</th>
                    <th>Status</th>
                    <th>Run at</th>
                    <th>Run by</th>
                    <th>Time taken</th>
                  </tr>
                </thead>
                <tbody>
                  {items.map((migration) => (
                    // A repeatable migration is listed once per run, under the same script name
                    <tr key={`${migration.script} ${migration.installedOn}`}>
                      <td>{migration.version ?? 'Repeatable'}</td>
                      <td>
                        <div className="font-medium">{migration.description}</div>
                        <div className="text-xs opacity-85">{migration.script}</div>
                      </td>
                      <td>
                        <StatusBadge status={migration.state} />
                      </td>
                      <td className="whitespace-nowrap">
                        {migration.installedOn ? formatDateTime(migration.installedOn) : 'Not run yet'}
                      </td>
                      <td>{migration.installedBy}</td>
                      <td className="whitespace-nowrap">
                        {migration.executionTimeMs !== null && `${migration.executionTimeMs} ms`}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </QueryView>
      </Card>
    </>
  )
}
