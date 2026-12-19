import { Plus } from 'lucide-react'
import { Link } from 'react-router'
import { Avatar } from '../components/Avatar'
import { Card } from '../components/Card'
import { ChangeButton } from '../components/ChangeButton'
import { EmptyState } from '../components/EmptyState'
import { SelectField } from '../components/Field'
import { PageHeader } from '../components/PageHeader'
import { Pagination } from '../components/Pagination'
import { QueryView } from '../components/QueryView'
import { SearchField } from '../components/SearchInput'
import { StatusBadge } from '../components/StatusBadge'
import { useFilters } from '../lib/filters'
import { formatDateTime, humanize } from '../lib/format'
import { changeStatus, useShops } from './queries'
import { SHOP_CATEGORIES, SHOP_STATUSES } from './schemas'

export function ShopsPage() {
  const { page, active, resets, initialSearch, get, set, clear } = useFilters()
  const shops = useShops({ page, search: get('search'), status: get('status'), category: get('category') })
  return (
    <>
      <PageHeader title="Shops">
        <Link to="/shops/new" className="btn btn-primary">
          <Plus className="size-5" />
          Add shop
        </Link>
      </PageHeader>
      <Card>
        <div className="grid items-end gap-x-4 sm:grid-cols-[2fr_1fr_1fr_auto]">
          <SearchField
            key={resets}
            label="Search"
            placeholder="Name, city or phone"
            defaultValue={initialSearch}
            onSearch={(text) => set('search', text)}
          />
          <SelectField
            label="Status"
            options={SHOP_STATUSES}
            placeholder="All except deleted"
            value={get('status')}
            onChange={(event) => set('status', event.currentTarget.value)}
          />
          <SelectField
            label="Category"
            options={SHOP_CATEGORIES}
            placeholder="All categories"
            value={get('category')}
            onChange={(event) => set('category', event.currentTarget.value)}
          />
          <button
            type="button"
            className="btn btn-ghost my-1 max-sm:disabled:hidden"
            disabled={!active}
            onClick={clear}
          >
            Clear filters
          </button>
        </div>
        <QueryView query={shops}>
          {({ items, totalItems, totalPages }) =>
            items.length === 0 ? (
              <EmptyState text={active ? 'No shops found' : 'No shops yet'}>
                {active ? (
                  <button type="button" className="btn" onClick={clear}>
                    Show all shops
                  </button>
                ) : (
                  <Link to="/shops/new" className="btn btn-primary">
                    Add the first shop
                  </Link>
                )}
              </EmptyState>
            ) : (
              <>
                <div className="overflow-x-auto">
                  <table className="table">
                    <thead>
                      <tr>
                        <th>Shop</th>
                        <th className="max-md:hidden">Owner</th>
                        <th className="max-md:hidden">Phone</th>
                        <th>Status</th>
                        <th className="max-md:hidden">Added</th>
                        <th>
                          <span className="sr-only">Actions</span>
                        </th>
                      </tr>
                    </thead>
                    <tbody>
                      {items.map((shop) => (
                        <tr key={shop.id} className="relative hover:bg-base-200">
                          <td>
                            <div className="flex items-center gap-3">
                              <Avatar name={shop.name} />
                              <div>
                                {/* The link covers the whole row */}
                                <Link to={`/shops/${shop.id}`} className="font-semibold after:absolute after:inset-0">
                                  {shop.name}
                                </Link>
                                <div className="text-xs opacity-85">
                                  {humanize(shop.category)}, {shop.city}
                                </div>
                              </div>
                            </div>
                          </td>
                          <td className="max-md:hidden">{shop.owner.name}</td>
                          <td className="whitespace-nowrap max-md:hidden">{shop.contactNumber}</td>
                          <td>
                            <StatusBadge status={shop.status} />
                          </td>
                          <td className="whitespace-nowrap max-md:hidden">{formatDateTime(shop.createdAt)}</td>
                          <td className="text-right">
                            {shop.status === 'PENDING' && (
                              <ChangeButton
                                change={changeStatus(shop.id, 'ACTIVE', `${shop.name} approved`)}
                                className="btn relative z-1 btn-sm btn-primary"
                              >
                                Approve
                              </ChangeButton>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                <Pagination {...{ page, totalItems, totalPages }} onChange={(next) => set('page', String(next))} />
              </>
            )
          }
        </QueryView>
      </Card>
    </>
  )
}
