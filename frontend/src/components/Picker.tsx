import { useId, useState } from 'react'
import { type PickerSource, usePickerOptions } from '../admin/queries'
import type { Reference } from '../admin/schemas'
import { FieldFrame } from './Field'
import { SearchInput } from './SearchInput'

interface PickerProps {
  label: string
  /** The form field that receives the chosen id. */
  name: string
  source: PickerSource
  initial?: Reference | null
  error?: string
  emptyText: string
}

/** Finds and chooses one record by name. Unlike a select, it works with any number of records. */
export function Picker({ label, name, source, initial = null, error, emptyText }: PickerProps) {
  const id = useId()
  const [chosen, setChosen] = useState(initial)
  const [search, setSearch] = useState('')
  const options = usePickerOptions(source, search)
  return (
    <FieldFrame id={id} label={label} error={chosen ? undefined : error}>
      <input type="hidden" name={name} value={chosen?.id ?? ''} />
      {chosen ? (
        <div className="flex items-center justify-between gap-2 rounded-field border border-base-300 p-2 pl-3 text-sm">
          {chosen.name}
          <button id={id} type="button" className="btn btn-ghost btn-xs" onClick={() => setChosen(null)}>
            Change
          </button>
        </div>
      ) : (
        <>
          <SearchInput id={id} placeholder="Search by name" onSearch={setSearch} aria-invalid={!!error} />
          <ul className="menu w-full rounded-box bg-base-200">
            {options.data?.map((option) => (
              <li key={option.id}>
                <button
                  type="button"
                  onClick={() => {
                    setChosen(option)
                    setSearch('')
                  }}
                >
                  {option.name}
                </button>
              </li>
            ))}
            {options.data?.length === 0 && <li className="px-3 py-1">{search ? 'No match' : emptyText}</li>}
            {options.isPending && <li className="px-3 py-1">Loading</li>}
            {options.isError && <li className="px-3 py-1 text-danger">{options.error.message}</li>}
          </ul>
        </>
      )}
    </FieldFrame>
  )
}
