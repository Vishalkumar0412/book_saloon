import type { ReactNode } from 'react'
import { Link, useParams } from 'react-router'
import { Card } from '../components/Card'
import { ChangeButton } from '../components/ChangeButton'
import { ConfirmButton } from '../components/ConfirmButton'
import { ErrorAlert } from '../components/ErrorAlert'
import { PageHeader } from '../components/PageHeader'
import { QueryView } from '../components/QueryView'
import { StatusBadge } from '../components/StatusBadge'
import { formatDateTime, humanize } from '../lib/format'
import { changeStatus, useChange, useShop } from './queries'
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
      <PageHeader title={shop.name} back={{ to: '/shops', label: 'Shops' }}>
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
              change={{ method: 'DELETE', path: `/shops/${shop.id}`, done: 'Shop deleted' }}
              className="btn text-danger"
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
  const toggleOpen = useChange()
  return (
    <Card>
      <div className="flex flex-wrap items-center gap-3">
        <StatusBadge status={shop.status} />
        {shop.status === 'ACTIVE' && (
          <label className="label text-base-content">
            <input
              type="checkbox"
              className="toggle toggle-success"
              checked={shop.isOpen}
              disabled={toggleOpen.isPending}
              onChange={() =>
                toggleOpen.mutate({
                  method: 'PATCH',
                  path: `/shops/${shop.id}/open`,
                  body: { isOpen: !shop.isOpen },
                  done: shop.isOpen ? 'Shop closed' : 'Shop opened',
                })
              }
            />
            {shop.isOpen ? 'Open now' : 'Closed now'}
          </label>
        )}
        <div className="ml-auto flex gap-2">
          {(shop.status === 'PENDING' || shop.status === 'INACTIVE') && (
            <ChangeButton
              change={changeStatus(shop.id, 'ACTIVE', shop.status === 'PENDING' ? 'Shop approved' : 'Shop activated')}
              className="btn btn-primary"
            >
              {shop.status === 'PENDING' ? 'Approve' : 'Activate'}
            </ChangeButton>
          )}
          {(shop.status === 'PENDING' || shop.status === 'ACTIVE') && (
            <ChangeButton
              change={changeStatus(
                shop.id,
                'INACTIVE',
                shop.status === 'PENDING' ? 'Shop rejected' : 'Shop deactivated',
              )}
              className="btn"
            >
              {shop.status === 'PENDING' ? 'Reject' : 'Deactivate'}
            </ChangeButton>
          )}
        </div>
      </div>
      <ErrorAlert error={toggleOpen.error} />
    </Card>
  )
}

function Detail({ label, children }: { label: string; children: ReactNode }) {
  return (
    <>
      <dt className="opacity-85">{label}</dt>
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
