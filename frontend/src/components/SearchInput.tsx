import { type ComponentProps, useRef } from 'react'

interface SearchInputProps extends Omit<ComponentProps<'input'>, 'onChange'> {
  onSearch: (text: string) => void
}

/** Reports the text once typing pauses, so there is no request for every key. */
export function SearchInput({ onSearch, ...input }: SearchInputProps) {
  const timer = useRef<number>(undefined)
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
