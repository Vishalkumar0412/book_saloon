import { useState } from 'react'
import { Card } from '../components/Card'
import { ErrorAlert } from '../components/ErrorAlert'
import { Modal } from '../components/Modal'
import { formatTime, humanize } from '../lib/format'
import { useChange } from './queries'
import { DAYS, type Shop, type Timing } from './schemas'

/** A shop open past midnight closes at an earlier time than it opens. */
const closesNextDay = ({ isClosed, opensAt, closesAt }: Timing) =>
  !isClosed && !!opensAt && !!closesAt && closesAt < opensAt

export function ShopTimings({ shop, readOnly }: { shop: Shop; readOnly: boolean }) {
  const [editing, setEditing] = useState(false)
  return (
    <Card
      title="Timings"
      action={
        !readOnly && (
          <button type="button" className="btn btn-sm" onClick={() => setEditing(true)}>
            Edit timings
          </button>
        )
      }
    >
      {shop.timings.length === 0 ? (
        <p>Not added yet</p>
      ) : (
        <dl className="grid grid-cols-[auto_1fr] gap-x-6 gap-y-2">
          {shop.timings.map((timing) => (
            <div key={timing.dayOfWeek} className="contents">
              <dt className="opacity-85">{humanize(timing.dayOfWeek)}</dt>
              <dd className="tabular-nums">
                {timing.isClosed || !timing.opensAt || !timing.closesAt
                  ? 'Closed'
                  : `${formatTime(timing.opensAt)} to ${formatTime(timing.closesAt)}`}
                {closesNextDay(timing) && ' (next day)'}
              </dd>
            </div>
          ))}
        </dl>
      )}
      {editing && <TimingsForm shop={shop} onClose={() => setEditing(false)} />}
    </Card>
  )
}

function TimingsForm({ shop, onClose }: { shop: Shop; onClose: () => void }) {
  const save = useChange()
  const [timings, setTimings] = useState(() =>
    DAYS.map((dayOfWeek): Timing => {
      const saved = shop.timings.find((timing) => timing.dayOfWeek === dayOfWeek)
      return {
        dayOfWeek,
        isClosed: saved?.isClosed ?? false,
        opensAt: formatTime(saved?.opensAt ?? '09:00'),
        closesAt: formatTime(saved?.closesAt ?? '20:00'),
      }
    }),
  )
  const edit = (dayOfWeek: string, values: Partial<Timing>) =>
    setTimings((all) => all.map((timing) => (timing.dayOfWeek === dayOfWeek ? { ...timing, ...values } : timing)))

  return (
    <Modal title="Edit timings" onClose={onClose}>
      <form
        className="grid gap-3"
        onSubmit={(event) => {
          event.preventDefault()
          save.mutate(
            { method: 'PUT', path: `/shops/${shop.id}/timings`, body: { timings }, done: 'Timings saved' },
            { onSuccess: onClose },
          )
        }}
      >
        {timings.map((timing) => {
          const { dayOfWeek, isClosed, opensAt, closesAt } = timing
          return (
            <fieldset key={dayOfWeek} className="flex flex-wrap items-center gap-2">
              <legend className="sr-only">{humanize(dayOfWeek)}</legend>
              <label className="label w-full text-base-content sm:w-32">
                <input
                  type="checkbox"
                  className="checkbox checkbox-sm"
                  checked={!isClosed}
                  onChange={() => edit(dayOfWeek, { isClosed: !isClosed })}
                />
                {humanize(dayOfWeek)}
              </label>
              {isClosed ? (
                <span className="flex h-8 items-center">Closed</span>
              ) : (
                <>
                  <input
                    type="time"
                    required
                    aria-label={`${humanize(dayOfWeek)} opens at`}
                    className="input input-sm w-28"
                    value={opensAt ?? ''}
                    onChange={(event) => edit(dayOfWeek, { opensAt: event.currentTarget.value })}
                  />
                  to
                  <input
                    type="time"
                    required
                    aria-label={`${humanize(dayOfWeek)} closes at`}
                    className="input input-sm w-28"
                    value={closesAt ?? ''}
                    onChange={(event) => edit(dayOfWeek, { closesAt: event.currentTarget.value })}
                  />
                  {closesNextDay(timing) && <span className="text-sm">next day</span>}
                </>
              )}
            </fieldset>
          )
        })}
        <ErrorAlert error={save.error} />
        <button type="submit" className="btn btn-primary" disabled={save.isPending}>
          Save timings
        </button>
      </form>
    </Modal>
  )
}
