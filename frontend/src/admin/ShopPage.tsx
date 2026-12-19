import type { ReactNode } from 'react'
import { Link, useParams } from 'react-router'
import { Card } from '../components/Card'
import { ConfirmButton } from '../components/ConfirmButton'
import { ErrorAlert } from '../components/ErrorAlert'
import { PageHeader } from '../components/PageHeader'
import { QueryView } from '../components/QueryView'
import { StatusBadge } from '../components/StatusBadge'
import { formatDateTime, humanize } from '../lib/format'
import { useChange, useShop } from './queries'
import type { Reference, Shop } from './schemas'
import { ShopImages } from './ShopImages'
import { ShopServices } from './ShopServices'
import { ShopTimings } from './ShopTimings'

export function ShopPage() {
  const { id = '' } = useParams()
  return (
    // The key resets dialogs and errors when moving between a shop and its branch
    <QueryView key={id} query={useShop(id)}>
      {(shop) => <ShopDetails shop={shop} />}
    </QueryView>
  )
}

function ShopDetails({ shop }: { shop: Shop }) {
  const { address } = shop
  const readOnly = shop.status === 'DELETED'
  return (
    <div className="grid gap-6">
      <PageHeader title={shop.name}>
        <Link to={`/audit-logs?entityId=${shop.id}`} className="btn">
          History
        </Link>
        {!readOnly && (
          <>
            <Link to={`/shops/${shop.id}/edit`} className="btn">
              Edit
            </Link>
            <ConfirmButton
              label="Delete"
              question={`Delete ${shop.name}?`}
              detail="Its staff will no longer belong to a shop. This cannot be undone here."
              change={{ method: 'DELETE', path: `/shops/${shop.id}` }}
              className="btn btn-outline btn-error"
            />
          </>
        )}
      </PageHeader>

      <StatusCard shop={shop} />

      <div className="grid items-start gap-6 lg:grid-cols-2">
        <Card title="Details">
          <dl className="grid grid-cols-[auto_1fr] gap-x-6 gap-y-2">
            <Detail label="Category">{humanize(shop.category)}</Detail>
            <Detail label="For">{humanize(shop.shopType)}</Detail>
            <Detail label="Owner">{shop.owner.name}</Detail>
            <Detail label="Phone">{shop.contactNumber}</Detail>
            <Detail label="Email">{shop.email ?? 'Not added'}</Detail>
            <Detail label="Address">
              {[address.line1, address.line2, address.city, `${address.state} ${address.postalCode}`, address.country]
                .filter(Boolean)
                .join(', ')}
            </Detail>
            {shop.parentShop && (
              <Detail label="Branch of">
                <ShopLink shop={shop.parentShop} />
              </Detail>
            )}
            <Detail label="Added">{formatDateTime(shop.createdAt)}</Detail>
            {shop.description && (
              <Detail label="About">
                <span className="whitespace-pre-line">{shop.description}</span>
              </Detail>
            )}
          </dl>
        </Card>
        <ShopTimings shop={shop} readOnly={readOnly} />
      </div>

      <ShopServices shop={shop} readOnly={readOnly} />
      <ShopImages shop={shop} readOnly={readOnly} />

      <div className="grid items-start gap-6 lg:grid-cols-2">
        <Card title="Staff">
          <NameList items={shop.staff} empty="No staff yet. Add them under Users with the role Staff." />
        </Card>
        <Card title="Branches">
          <NameList items={shop.branches} empty="No branches" render={(branch) => <ShopLink shop={branch} />} />
        </Card>
      </div>
    </div>
  )
}

function StatusCard({ shop }: { shop: Shop }) {
  const change = useChange()
  const setStatus = (status: string) =>
    change.mutate({ method: 'PATCH', path: `/shops/${shop.id}/status`, body: { status } })
  return (
    <Card>
      <div className="flex flex-wrap items-center gap-3">
        <StatusBadge status={shop.status} />
        {shop.status === 'ACTIVE' && (
          <label className="label">
            <input
              type="checkbox"
              className="toggle toggle-success"
              checked={shop.isOpen}
              disabled={change.isPending}
              onChange={() =>
                change.mutate({ method: 'PATCH', path: `/shops/${shop.id}/open`, body: { isOpen: !shop.isOpen } })
              }
            />
            {shop.isOpen ? 'Open now' : 'Closed now'}
          </label>
        )}
        <div className="ml-auto flex gap-2">
          {(shop.status === 'PENDING' || shop.status === 'INACTIVE') && (
            <button
              type="button"
              className="btn btn-primary btn-sm"
              disabled={change.isPending}
              onClick={() => setStatus('ACTIVE')}
            >
              {shop.status === 'PENDING' ? 'Approve' : 'Activate'}
            </button>
          )}
          {(shop.status === 'PENDING' || shop.status === 'ACTIVE') && (
            <button
              type="button"
              className="btn btn-sm"
              disabled={change.isPending}
              onClick={() => setStatus('INACTIVE')}
            >
              {shop.status === 'PENDING' ? 'Reject' : 'Deactivate'}
            </button>
          )}
        </div>
      </div>
      <ErrorAlert error={change.error} />
    </Card>
  )
}

function Detail({ label, children }: { label: string; children: ReactNode }) {
  return (
    <>
      <dt className="opacity-70">{label}</dt>
      <dd className="min-w-0 break-words">{children}</dd>
    </>
  )
}

function ShopLink({ shop }: { shop: Reference }) {
  return (
    <Link to={`/shops/${shop.id}`} className="link">
      {shop.name}
    </Link>
  )
}

interface NameListProps {
  items: Reference[]
  empty: string
  render?: (item: Reference) => ReactNode
}

function NameList({ items, empty, render = (item) => item.name }: NameListProps) {
  if (items.length === 0) return <p>{empty}</p>
  return (
    <ul className="grid gap-1">
      {items.map((item) => (
        <li key={item.id}>{render(item)}</li>
      ))}
    </ul>
  )
}
