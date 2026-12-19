import { Plus } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { Avatar } from '../components/Avatar'
import { Card } from '../components/Card'
import { ConfirmButton } from '../components/ConfirmButton'
import { EmptyState } from '../components/EmptyState'
import { ErrorAlert } from '../components/ErrorAlert'
import { CheckboxesField, Field, SelectField } from '../components/Field'
import { Modal } from '../components/Modal'
import { PageHeader } from '../components/PageHeader'
import { Pagination } from '../components/Pagination'
import { Picker } from '../components/Picker'
import { QueryView } from '../components/QueryView'
import { SearchField } from '../components/SearchInput'
import { StatusBadge } from '../components/StatusBadge'
import { SubmitButton } from '../components/SubmitButton'
import { useFilters } from '../lib/filters'
import { useZodForm } from '../lib/form'
import { formatDate, humanize } from '../lib/format'
import { useChange, useUsers } from './queries'
import { EDITABLE_ROLES, ROLES, type User, USER_STATUSES, userFormSchema } from './schemas'

export function UsersPage() {
  const { page, active, resets, initialSearch, get, set, clear } = useFilters()
  const users = useUsers({ page, search: get('search'), role: get('role'), status: get('status') })
  const [editing, setEditing] = useState<User | 'new' | null>(null)
  return (
    <>
      <PageHeader title="Users">
        <button type="button" className="btn btn-primary" onClick={() => setEditing('new')}>
          <Plus className="size-5" />
          Add user
        </button>
      </PageHeader>
      <Card>
        <div className="grid items-end gap-x-4 sm:grid-cols-[2fr_1fr_1fr_auto]">
          <SearchField
            key={resets}
            label="Search"
            placeholder="Name, email or mobile"
            defaultValue={initialSearch}
            onSearch={(text) => set('search', text)}
          />
          <SelectField
            label="Role"
            options={ROLES}
            placeholder="All roles"
            value={get('role')}
            onChange={(event) => set('role', event.currentTarget.value)}
          />
          <SelectField
            label="Status"
            options={USER_STATUSES}
            placeholder="All except deleted"
            value={get('status')}
            onChange={(event) => set('status', event.currentTarget.value)}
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
        <QueryView query={users}>
          {({ items, totalItems, totalPages }) =>
            items.length === 0 ? (
              <EmptyState text="No users found">
                <button type="button" className="btn" onClick={clear}>
                  Show all users
                </button>
              </EmptyState>
            ) : (
              <>
                <div className="overflow-x-auto">
                  <table className="table [&_:is(td,th)]:px-2">
                    <thead>
                      <tr>
                        <th>Name</th>
                        <th>Contact</th>
                        <th>Roles</th>
                        <th>Status</th>
                        <th>
                          <span className="sr-only">Actions</span>
                        </th>
                      </tr>
                    </thead>
                    <tbody>
                      {items.map((user) => (
                        <UserRow key={user.id} user={user} onEdit={() => setEditing(user)} />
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
      {editing && <UserForm user={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />}
    </>
  )
}

function UserRow({ user, onEdit }: { user: User; onEdit: () => void }) {
  const editable = !user.roles.includes('ADMIN') && user.status !== 'DELETED'
  const suspended = user.status === 'SUSPENDED'
  const name = user.fullName ?? user.mobileNumber ?? user.email ?? 'this user'
  return (
    <tr className="hover:bg-base-200">
      <td>
        <div className="flex items-center gap-3">
          <Avatar name={user.fullName ?? '?'} />
          <div>
            <div className="font-semibold">{user.fullName ?? 'No name'}</div>
            <div className="text-xs whitespace-nowrap opacity-85">Joined {formatDate(user.createdAt)}</div>
          </div>
        </div>
      </td>
      <td>
        <Contact value={user.email} verified={user.isEmailVerified} />
        <Contact value={user.mobileNumber} verified={user.isMobileVerified} />
      </td>
      <td>
        {user.roles.map((role) => (
          <div key={role} className="whitespace-nowrap">
            {humanize(role)}
          </div>
        ))}
        {user.shop && (
          <Link to={`/shops/${user.shop.id}`} className="link block text-xs">
            {user.shop.name}
          </Link>
        )}
      </td>
      <td>
        <StatusBadge status={user.status} />
      </td>
      <td>
        <div className="flex justify-end gap-1">
          <Link to={`/audit-logs?entityId=${user.id}`} className="btn btn-ghost btn-sm px-2">
            History
          </Link>
          {editable && (
            <>
              <button type="button" className="btn btn-ghost btn-sm px-2" onClick={onEdit}>
                Edit
              </button>
              <ConfirmButton
                label={suspended ? 'Activate' : 'Suspend'}
                question={`${suspended ? 'Activate' : 'Suspend'} ${name}?`}
                detail={suspended ? 'They can log in again.' : 'They are logged out and cannot log in.'}
                change={{
                  method: 'PATCH',
                  path: `/users/${user.id}/status`,
                  body: { status: suspended ? 'ACTIVE' : 'SUSPENDED' },
                  done: suspended ? 'User activated' : 'User suspended',
                }}
                className="btn btn-ghost btn-sm px-2"
              />
              <ConfirmButton
                label="Delete"
                question={`Delete ${name}?`}
                detail="They can no longer log in to this account. This cannot be undone here."
                change={{ method: 'DELETE', path: `/users/${user.id}`, done: 'User deleted' }}
                className="btn btn-ghost btn-sm px-2 text-danger"
              />
            </>
          )}
        </div>
      </td>
    </tr>
  )
}

function Contact({ value, verified }: { value: string | null; verified: boolean }) {
  if (!value) return null
  return (
    <div className="whitespace-nowrap">
      {value} {!verified && <span className="text-xs opacity-85">(not verified)</span>}
    </div>
  )
}

function UserForm({ user, onClose }: { user?: User; onClose: () => void }) {
  const save = useChange()
  const [isStaff, setIsStaff] = useState(user?.roles.includes('STAFF') ?? false)
  const { formProps, errorFor } = useZodForm(userFormSchema, save.error, (body) =>
    save.mutate(
      {
        method: user ? 'PUT' : 'POST',
        path: user ? `/users/${user.id}` : '/users',
        body,
        done: user ? 'User saved' : 'User added',
      },
      { onSuccess: onClose },
    ),
  )
  return (
    <Modal title={user ? 'Edit user' : 'Add user'} onClose={onClose}>
      <form {...formProps} className="grid gap-2">
        <ErrorAlert error={save.error} />
        <Field label="Full name" name="fullName" defaultValue={user?.fullName ?? ''} error={errorFor('fullName')} />
        <Field label="Email" name="email" type="email" defaultValue={user?.email ?? ''} error={errorFor('email')} />
        <Field
          label="Mobile number"
          name="mobileNumber"
          type="tel"
          placeholder="+919876543210"
          defaultValue={user?.mobileNumber ?? ''}
          error={errorFor('mobileNumber')}
        />
        <CheckboxesField
          label="Roles"
          name="roles"
          options={EDITABLE_ROLES}
          defaultValue={user?.roles ?? []}
          onToggle={(role, checked) => role === 'STAFF' && setIsStaff(checked)}
          error={errorFor('roles')}
        />
        {isStaff && (
          <Picker
            label="Works at"
            name="shopId"
            source="shops"
            initial={user?.shop}
            emptyText="No shops yet"
            error={errorFor('shopId')}
          />
        )}
        <div className="mt-2">
          <SubmitButton pending={save.isPending}>{user ? 'Save changes' : 'Add user'}</SubmitButton>
        </div>
      </form>
    </Modal>
  )
}
