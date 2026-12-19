import { Link } from 'react-router'
import { Card } from '../components/Card'
import { SelectField } from '../components/Field'
import { PageHeader } from '../components/PageHeader'
import { Pagination } from '../components/Pagination'
import { QueryView } from '../components/QueryView'
import { SearchInput } from '../components/SearchInput'
import { StatusBadge } from '../components/StatusBadge'
import { useFilters } from '../lib/filters'
import { formatDateTime, humanize } from '../lib/format'
import { useShops } from './queries'
import { SHOP_CATEGORIES, SHOP_STATUSES } from './schemas'

export function ShopsPage() {
  const { page, get, set } = useFilters()
  const shops = useShops({ page, search: get('search'), status: get('status'), category: get('category') })
  return (
    <>
      <PageHeader title="Shops">
        <Link to="/shops/new" className="btn btn-primary">
          Add shop
        </Link>
      </PageHeader>
      <Card>
        <div className="grid items-end gap-x-4 sm:grid-cols-3">
          <div className="fieldset">
            <label className="fieldset-legend" htmlFor="shop-search">
              Search
            </label>
            <SearchInput
              id="shop-search"
              placeholder="Name, city or phone"
              defaultValue={get('search')}
              onSearch={(text) => set('search', text)}
            />
          </div>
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
        </div>
        <QueryView query={shops}>
          {({ items, totalItems, totalPages }) => (
            <>
              <div className="overflow-x-auto">
                <table className="table">
                  <thead>
                    <tr>
                      <th>Shop</th>
                      <th>Owner</th>
                      <th>Phone</th>
                      <th>Status</th>
                      <th>Added</th>
                    </tr>
                  </thead>
                  <tbody>
                    {items.map((shop) => (
                      <tr key={shop.id}>
                        <td>
                          <Link to={`/shops/${shop.id}`} className="link font-medium link-hover">
                            {shop.name}
                          </Link>
                          <div className="text-xs opacity-70">
                            {humanize(shop.category)}, {shop.city}
                          </div>
                        </td>
                        <td>{shop.owner.name}</td>
                        <td className="whitespace-nowrap">{shop.contactNumber}</td>
                        <td>
                          <StatusBadge status={shop.status} />
                        </td>
                        <td className="whitespace-nowrap">{formatDateTime(shop.createdAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
                {items.length === 0 && <p className="p-6 text-center">No shops found</p>}
              </div>
              <Pagination {...{ page, totalItems, totalPages }} onChange={(next) => set('page', String(next))} />
            </>
          )}
        </QueryView>
      </Card>
    </>
  )
}
