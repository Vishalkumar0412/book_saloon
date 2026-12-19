import { Card } from '../components/Card'
import { ConfirmButton } from '../components/ConfirmButton'
import { ErrorAlert } from '../components/ErrorAlert'
import { useChange } from './queries'
import type { Shop } from './schemas'

/** Admins can reorder and delete images, but not add new ones. */
export function ShopImages({ shop, readOnly }: { shop: Shop; readOnly: boolean }) {
  const reorder = useChange()
  const path = `/shops/${shop.id}/images`

  function swap(from: number, to: number) {
    const imageIds = shop.images.map((image) => image.id)
    ;[imageIds[from], imageIds[to]] = [imageIds[to], imageIds[from]]
    reorder.mutate({ method: 'PUT', path, body: { imageIds }, done: 'Image order saved' })
  }

  return (
    <Card title="Images">
      <ErrorAlert error={reorder.error} />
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
                <div className="flex items-center justify-between">
                  <button
                    type="button"
                    className="btn btn-square btn-ghost btn-sm"
                    aria-label={`Move image ${index + 1} earlier`}
                    disabled={index === 0 || reorder.isPending}
                    onClick={() => swap(index, index - 1)}
                  >
                    ←
                  </button>
                  <ConfirmButton
                    label="Delete"
                    question="Delete this image?"
                    detail="It will be removed from the shop."
                    change={{ method: 'DELETE', path: `${path}/${image.id}`, done: 'Image deleted' }}
                    className="btn btn-ghost btn-sm text-danger"
                  />
                  <button
                    type="button"
                    className="btn btn-square btn-ghost btn-sm"
                    aria-label={`Move image ${index + 1} later`}
                    disabled={index === shop.images.length - 1 || reorder.isPending}
                    onClick={() => swap(index, index + 1)}
                  >
                    →
                  </button>
                </div>
              )}
            </li>
          ))}
        </ul>
      )}
    </Card>
  )
}
