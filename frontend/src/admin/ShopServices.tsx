import { useState } from 'react'
import { Card } from '../components/Card'
import { ConfirmButton } from '../components/ConfirmButton'
import { ErrorAlert } from '../components/ErrorAlert'
import { Field, SelectField, TextAreaField } from '../components/Field'
import { Modal } from '../components/Modal'
import { StatusBadge } from '../components/StatusBadge'
import { SubmitButton } from '../components/SubmitButton'
import { useZodForm } from '../lib/form'
import { formatPrice } from '../lib/format'
import { useChange } from './queries'
import { SERVICE_STATUSES, serviceFormSchema, type Shop, type ShopService } from './schemas'

export function ShopServices({ shop, readOnly }: { shop: Shop; readOnly: boolean }) {
  const [editing, setEditing] = useState<ShopService | 'new' | null>(null)
  const path = `/shops/${shop.id}/services`
  return (
    <Card
      title="Services"
      action={
        !readOnly && (
          <button type="button" className="btn btn-sm" onClick={() => setEditing('new')}>
            Add service
          </button>
        )
      }
    >
      {shop.services.length === 0 ? (
        <p>No services yet</p>
      ) : (
        <div className="overflow-x-auto">
          <table className="table">
            <thead>
              <tr>
                <th>Service</th>
                <th>Price</th>
                <th>Time</th>
                <th>Status</th>
                <th>
                  <span className="sr-only">Actions</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {shop.services.map((service) => (
                <tr key={service.id}>
                  <td>
                    <div className="font-medium">{service.name}</div>
                    {service.description && <div className="text-xs opacity-85">{service.description}</div>}
                  </td>
                  <td>{formatPrice(service.price)}</td>
                  <td className="whitespace-nowrap">{service.durationMinutes} min</td>
                  <td>
                    <StatusBadge status={service.status} />
                  </td>
                  <td>
                    {!readOnly && (
                      <div className="flex justify-end gap-1">
                        <button type="button" className="btn btn-ghost btn-sm" onClick={() => setEditing(service)}>
                          Edit
                        </button>
                        <ConfirmButton
                          label="Delete"
                          question={`Delete ${service.name}?`}
                          detail="The shop will no longer offer this service."
                          change={{ method: 'DELETE', path: `${path}/${service.id}`, done: 'Service deleted' }}
                          className="btn btn-ghost btn-sm text-danger"
                        />
                      </div>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {editing && (
        <ServiceForm path={path} service={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />
      )}
    </Card>
  )
}

function ServiceForm({ path, service, onClose }: { path: string; service?: ShopService; onClose: () => void }) {
  const save = useChange()
  const { formProps, errorFor } = useZodForm(serviceFormSchema, save.error, (body) =>
    save.mutate(
      {
        method: service ? 'PUT' : 'POST',
        path: service ? `${path}/${service.id}` : path,
        body,
        done: service ? 'Service saved' : 'Service added',
      },
      { onSuccess: onClose },
    ),
  )
  return (
    <Modal title={service ? 'Edit service' : 'Add service'} onClose={onClose}>
      <form {...formProps} className="grid gap-2">
        <ErrorAlert error={save.error} />
        <Field label="Service name" name="name" defaultValue={service?.name} error={errorFor('name')} />
        <div className="grid gap-x-4 sm:grid-cols-2">
          <Field
            label="Price"
            name="price"
            prefix="₹"
            inputMode="decimal"
            defaultValue={service?.price}
            error={errorFor('price')}
          />
          <Field
            label="Time in minutes"
            name="durationMinutes"
            inputMode="numeric"
            defaultValue={service?.durationMinutes}
            error={errorFor('durationMinutes')}
          />
        </div>
        <TextAreaField
          label="Description (optional)"
          name="description"
          defaultValue={service?.description ?? ''}
          error={errorFor('description')}
        />
        <SelectField
          label="Status"
          name="status"
          options={SERVICE_STATUSES}
          defaultValue={service?.status ?? 'ACTIVE'}
          error={errorFor('status')}
        />
        <div className="mt-2">
          <SubmitButton pending={save.isPending}>{service ? 'Save changes' : 'Add service'}</SubmitButton>
        </div>
      </form>
    </Modal>
  )
}
