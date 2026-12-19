import { useState } from 'react'
import { Card } from '../components/Card'
import { ConfirmButton } from '../components/ConfirmButton'
import { ErrorAlert } from '../components/ErrorAlert'
import { Field } from '../components/Field'
import { Modal } from '../components/Modal'
import { SubmitButton } from '../components/SubmitButton'
import { useZodForm } from '../lib/form'
import { useChange } from './queries'
import { imageFormSchema, type Shop } from './schemas'

export function ShopImages({ shop, readOnly }: { shop: Shop; readOnly: boolean }) {
  const [adding, setAdding] = useState(false)
  return (
    <Card
      title="Images"
      action={
        !readOnly && (
          <button type="button" className="btn btn-sm" onClick={() => setAdding(true)}>
            Add image
          </button>
        )
      }
    >
      {shop.images.length === 0 ? (
        <p>No images yet</p>
      ) : (
        <ul className="grid grid-cols-2 gap-4 sm:grid-cols-4">
          {shop.images.map((image, index) => (
            <li key={image.id} className="grid gap-2">
              <img
                src={image.imageUrl}
                alt={`${shop.name}, image ${index + 1}`}
                loading="lazy"
                referrerPolicy="no-referrer"
                className="aspect-square w-full rounded-box bg-base-200 object-cover"
              />
              {!readOnly && (
                <ConfirmButton
                  label="Delete"
                  question="Delete this image?"
                  detail="It will be removed from the shop."
                  change={{ method: 'DELETE', path: `/shops/${shop.id}/images/${image.id}` }}
                  className="btn btn-ghost btn-sm text-error"
                />
              )}
            </li>
          ))}
        </ul>
      )}
      {adding && <ImageForm shop={shop} onClose={() => setAdding(false)} />}
    </Card>
  )
}

function ImageForm({ shop, onClose }: { shop: Shop; onClose: () => void }) {
  const save = useChange()
  const { formProps, errorFor } = useZodForm(imageFormSchema, save.error, ({ imageUrl }) => {
    // Images are sorted, so one more than the last puts it at the end
    const displayOrder = (shop.images.at(-1)?.displayOrder ?? -1) + 1
    save.mutate(
      { method: 'POST', path: `/shops/${shop.id}/images`, body: { imageUrl, displayOrder } },
      { onSuccess: onClose },
    )
  })
  return (
    <Modal title="Add image" onClose={onClose}>
      <form {...formProps} className="grid gap-4">
        <ErrorAlert error={save.error} />
        <Field
          label="Image link"
          name="imageUrl"
          type="url"
          placeholder="https://"
          error={errorFor('imageUrl')}
        />
        <SubmitButton pending={save.isPending}>Add image</SubmitButton>
      </form>
    </Modal>
  )
}
