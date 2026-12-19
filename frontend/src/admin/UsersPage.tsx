import { useState } from 'react'
import { Link } from 'react-router'
import { Card } from '../components/Card'
import { ConfirmButton } from '../components/ConfirmButton'
import { ErrorAlert } from '../components/ErrorAlert'
import { Field, SelectField } from '../components/Field'
import { Modal } from '../components/Modal'
import { PageHeader } from '../components/PageHeader'
import { Pagination } from '../components/Pagination'
import { Picker } from '../components/Picker'
import { QueryView } from '../components/QueryView'
import { SearchInput } from '../components/SearchInput'
import { StatusBadge } from '../components/StatusBadge'
import { SubmitButton } from '../components/SubmitButton'
import { useFilters } from '../lib/filters'
import { useZodForm } from '../lib/form'
import { formatDateTime, humanize } from '../lib/format'
import { useChange, useUsers } from './queries'
import { EDITABLE_ROLES, ROLES, type User, USER_STATUSES, userFormSchema } from './schemas'

export function UsersPage() {
  const { page, get, set } = useFilters()
  const users = useUsers({ page, search: get('search'), role: get('role'), status: get('status') })
  const [editing, setEditing] = useState<User | 'new' | null>(null)
  return (
    <>
      <PageHeader title="Users">
        <button type="button" className="btn btn-primary" onClick={() => setEditing('new')}>
          Add user
        </button>
      </PageHeader>
      <Card>
        <div className="grid items-end gap-x-4 sm:grid-cols-3">
          <div className="fieldset">
            <label className="fieldset-legend" htmlFor="user-search">
              Search
            </label>
            <SearchInput
              id="user-search"
              placeholder="Name, email or mobile"
              defaultValue={get('search')}
              onSearch={(text) => set('search', text)}
            />
          </div>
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
        </div>
        <QueryView query={users}>
          {({ items, totalItems, totalPages }) => (
            <>
              <div className="overflow-x-auto">
                <table className="table">
                  <thead>
                    <tr>
                      <th>Name</th>
                      <th>Contact</th>
                      <th>Role</th>
                      <th>Status</th>
                      <th>Joined</th>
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
                {items.length === 0 && <p className="p-6 text-center">No users found</p>}
              </div>
              <Pagination {...{ page, totalItems, totalPages }} onChange={(next) => set('page', String(next))} />
            </>
          )}
        </QueryView>
      </Card>
      {editing && <UserForm user={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />}
    </>
  )
}

function UserRow({ user, onEdit }: { user: User; onEdit: () => void }) {
  const editable = user.role !== 'ADMIN' && user.status !== 'DELETED'
  const suspended = user.status === 'SUSPENDED'
  const name = user.fullName ?? user.mobileNumber ?? user.email ?? 'this user'
  return (
    <tr>
      <td className="font-medium">{user.fullName ?? 'No name'}</td>
      <td>
        <Contact value={user.email} verified={user.isEmailVerified} />
        <Contact value={user.mobileNumber} verified={user.isMobileVerified} />
      </td>
      <td>
        {humanize(user.role)}
        {user.shop && (
          <Link to={`/shops/${user.shop.id}`} className="link block text-xs">
            {user.shop.name}
          </Link>
        )}
      </td>
      <td>
        <StatusBadge status={user.status} />
      </td>
      <td className="whitespace-nowrap">{formatDateTime(user.createdAt)}</td>
      <td>
        <div className="flex justify-end gap-1">
          <Link to={`/audit-logs?entityId=${user.id}`} className="btn btn-ghost btn-sm">
            History
          </Link>
          {editable && (
            <>
              <button type="button" className="btn btn-ghost btn-sm" onClick={onEdit}>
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
                }}
                className="btn btn-ghost btn-sm"
              />
              <ConfirmButton
                label="Delete"
                question={`Delete ${name}?`}
                detail="They can no longer log in to this account. This cannot be undone here."
                change={{ method: 'DELETE', path: `/users/${user.id}` }}
                className="btn btn-ghost btn-sm text-error"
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
      {value} {!verified && <span className="text-xs opacity-70">(not verified)</span>}
    </div>
  )
}

function UserForm({ user, onClose }: { user?: User; onClose: () => void }) {
  const save = useChange()
  const [role, setRole] = useState<string>(user?.role ?? '')
  const { formProps, errorFor } = useZodForm(userFormSchema, save.error, (body) =>
    save.mutate(
      { method: user ? 'PUT' : 'POST', path: user ? `/users/${user.id}` : '/users', body },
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
        <SelectField
          label="Role"
          name="role"
          options={EDITABLE_ROLES}
          placeholder="Choose"
          value={role}
          onChange={(event) => setRole(event.currentTarget.value)}
          error={errorFor('role')}
        />
        {role === 'STAFF' && (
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
