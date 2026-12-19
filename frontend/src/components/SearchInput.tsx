import { type ComponentProps, useEffect, useId, useRef } from 'react'
import { FieldFrame } from './Field'

interface SearchInputProps extends Omit<ComponentProps<'input'>, 'onChange'> {
  onSearch: (text: string) => void
}

/** Reports the text once typing pauses, so there is no request for every key. */
export function SearchInput({ onSearch, ...input }: SearchInputProps) {
  const timer = useRef<number>(undefined)
  useEffect(() => () => clearTimeout(timer.current), [])
  return (
    <input
      type="search"
      className="input w-full"
      {...input}
      onChange={(event) => {
        const text = event.currentTarget.value.trim()
        clearTimeout(timer.current)
        timer.current = window.setTimeout(() => onSearch(text), 300)
      }}
      // Enter would submit the form around it
      onKeyDown={(event) => event.key === 'Enter' && event.preventDefault()}
    />
  )
}

export function SearchField({ label, ...input }: SearchInputProps & { label: string }) {
  const id = useId()
  return (
    <FieldFrame id={id} label={label}>
      <SearchInput id={id} {...input} />
    </FieldFrame>
  )
}
