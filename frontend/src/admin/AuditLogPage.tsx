import { z } from 'zod'
import { Card } from '../components/Card'
import { SelectField } from '../components/Field'
import { PageHeader } from '../components/PageHeader'
import { Pagination } from '../components/Pagination'
import { QueryView } from '../components/QueryView'
import { StatusBadge } from '../components/StatusBadge'
import { useFilters } from '../lib/filters'
import { formatDateTime, humanize } from '../lib/format'
import { useAuditLogs } from './queries'
import { AUDIT_ACTIONS, AUDIT_TYPES } from './schemas'

export function AuditLogPage() {
  const { page, get, set } = useFilters()
  const entityId = get('entityId')
  const logs = useAuditLogs({ page, entityId, entityType: get('entityType'), action: get('action') })
  return (
    <>
      <PageHeader title="Audit log">
        {entityId && (
          <button type="button" className="btn btn-sm" onClick={() => set('entityId', '')}>
            Showing one record. Show all
          </button>
        )}
      </PageHeader>
      <Card>
        <div className="grid gap-x-4 sm:grid-cols-2">
          <SelectField
            label="Record"
            options={AUDIT_TYPES}
            placeholder="All records"
            value={get('entityType')}
            onChange={(event) => set('entityType', event.currentTarget.value)}
          />
          <SelectField
            label="Action"
            options={AUDIT_ACTIONS}
            placeholder="All actions"
            value={get('action')}
            onChange={(event) => set('action', event.currentTarget.value)}
          />
        </div>
        <QueryView query={logs}>
          {({ items, totalItems, totalPages }) => (
            <>
              <div className="overflow-x-auto">
                <table className="table">
                  <thead>
                    <tr>
                      <th>When</th>
                      <th>Who</th>
                      <th>Action</th>
                      <th>Record</th>
                      <th>Changes</th>
                    </tr>
                  </thead>
                  <tbody>
                    {items.map((log) => (
                      <tr key={log.id} className="align-top">
                        <td className="whitespace-nowrap">{formatDateTime(log.createdAt)}</td>
                        <td>{log.actor}</td>
                        <td>
                          <StatusBadge status={log.action} />
                        </td>
                        <td className="whitespace-nowrap">{humanize(log.entityType.replace(/Entity$/, ''))}</td>
                        <td>{log.changes && <Changes changes={log.changes} />}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
                {items.length === 0 && <p className="p-6 text-center">Nothing recorded</p>}
              </div>
              <Pagination {...{ page, totalItems, totalPages }} onChange={(next) => set('page', String(next))} />
            </>
          )}
        </QueryView>
      </Card>
    </>
  )
}

/** Updates and deletes hold the old and new value of each field; creates hold just the value. */
const updateSchema = z.object({ old: z.unknown(), new: z.unknown() })

function Changes({ changes }: { changes: Record<string, unknown> }) {
  const fields = Object.entries(changes)
  return (
    <details>
      <summary className="cursor-pointer whitespace-nowrap">
        {fields.length} {fields.length === 1 ? 'field' : 'fields'}
      </summary>
      <dl className="mt-2 grid gap-1">
        {fields.map(([field, value]) => {
          const update = updateSchema.safeParse(value)
          return (
            <div key={field}>
              <dt className="inline font-medium">{humanize(field)}: </dt>
              <dd className="inline break-all">
                {update.success ? `${show(update.data.old)} → ${show(update.data.new)}` : show(value)}
              </dd>
            </div>
          )
        })}
      </dl>
    </details>
  )
}

const show = (value: unknown) => (value === null || value === undefined ? 'empty' : String(value))
