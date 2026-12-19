import { Link, useNavigate, useParams } from 'react-router'
import { Card } from '../components/Card'
import { ErrorAlert } from '../components/ErrorAlert'
import { Field, SelectField, TextAreaField } from '../components/Field'
import { PageHeader } from '../components/PageHeader'
import { Picker } from '../components/Picker'
import { QueryView } from '../components/QueryView'
import { SubmitButton } from '../components/SubmitButton'
import { useZodForm } from '../lib/form'
import { useChange, useShop } from './queries'
import { type Shop, SHOP_CATEGORIES, SHOP_TYPES, shopFormSchema, shopSchema, toShopRequest } from './schemas'

export function NewShopPage() {
  return (
    <>
      <PageHeader title="Add shop" back={{ to: '/shops', label: 'Shops' }} />
      <ShopForm />
    </>
  )
}

export function EditShopPage() {
  const { id = '' } = useParams()
  return (
    <>
      <PageHeader title="Edit shop" back={{ to: `/shops/${id}`, label: 'Shop' }} />
      <QueryView query={useShop(id)}>{(shop) => <ShopForm shop={shop} />}</QueryView>
    </>
  )
}

function ShopForm({ shop }: { shop?: Shop }) {
  const navigate = useNavigate()
  const save = useChange()
  const { formProps, errorFor } = useZodForm(shopFormSchema, save.error, (form) =>
    save.mutate(
      {
        method: shop ? 'PUT' : 'POST',
        path: shop ? `/shops/${shop.id}` : '/shops',
        body: toShopRequest(form),
        done: shop ? 'Shop saved' : 'Shop added. Approve it to make it active',
      },
      { onSuccess: (saved) => navigate(`/shops/${shopSchema.parse(saved).id}`) },
    ),
  )
  const field = (name: Parameters<typeof errorFor>[0]) => ({ name, error: errorFor(name) })
  return (
    <form {...formProps} className="grid gap-6">
      <Card title="Details">
        <div className="grid gap-x-4 sm:grid-cols-2">
          <Field label="Shop name" {...field('name')} defaultValue={shop?.name} />
          <Field label="Contact number" type="tel" {...field('contactNumber')} defaultValue={shop?.contactNumber} />
          <SelectField
            label="Category"
            options={SHOP_CATEGORIES}
            placeholder="Choose"
            {...field('category')}
            defaultValue={shop?.category}
          />
          <SelectField
            label="For"
            options={SHOP_TYPES}
            placeholder="Choose"
            {...field('shopType')}
            defaultValue={shop?.shopType}
          />
          <Field label="Email (optional)" type="email" {...field('email')} defaultValue={shop?.email ?? ''} />
        </div>
        <TextAreaField
          label="Description (optional)"
          {...field('description')}
          defaultValue={shop?.description ?? ''}
        />
      </Card>
      <Card title="Owner">
        <div className="grid gap-x-4 sm:grid-cols-2">
          <Picker
            label="Owner"
            source="owners"
            initial={shop?.owner}
            emptyText="No shop owners yet. Add one under Users first."
            {...field('ownerId')}
          />
          <Picker
            label="Main shop (only if this is a branch)"
            source="shops"
            initial={shop?.parentShop}
            emptyText="No shops yet"
            {...field('parentShopId')}
          />
        </div>
      </Card>
      <Card title="Address">
        <div className="grid gap-x-4 sm:grid-cols-2">
          <Field label="Address line 1" {...field('address.line1')} defaultValue={shop?.address.line1} />
          <Field
            label="Address line 2 (optional)"
            {...field('address.line2')}
            defaultValue={shop?.address.line2 ?? ''}
          />
          <Field label="City" {...field('address.city')} defaultValue={shop?.address.city} />
          <Field label="State" {...field('address.state')} defaultValue={shop?.address.state} />
          <Field label="PIN code" {...field('address.postalCode')} defaultValue={shop?.address.postalCode} />
          <Field label="Country" {...field('address.country')} defaultValue={shop?.address.country ?? 'India'} />
        </div>
      </Card>
      {/* Stays in view, because the form is longer than most screens */}
      <div className="sticky bottom-0 z-5 -mx-4 grid gap-3 border-t border-base-300 bg-base-200 px-4 py-3 sm:mx-0 sm:px-0">
        <ErrorAlert error={save.error} />
        <div className="grid grid-cols-[1fr_auto] gap-2 sm:max-w-sm">
          <SubmitButton pending={save.isPending}>{shop ? 'Save changes' : 'Add shop'}</SubmitButton>
          <Link to={shop ? `/shops/${shop.id}` : '/shops'} className="btn btn-ghost">
            Cancel
          </Link>
        </div>
      </div>
    </form>
  )
}
