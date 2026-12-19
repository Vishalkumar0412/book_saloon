import type { SubmitEvent, SyntheticEvent } from 'react'
import { useState } from 'react'
import { z } from 'zod'
import { ApiError } from './api'

/**
 * Checks a form with a Zod schema on submit, and then while the errors are being corrected. Error
 * messages come from the schema first, then from the backend's response to the last request.
 */
export function useZodForm<Schema extends z.ZodObject>(
  schema: Schema,
  submitError: Error | null,
  onValid: (values: z.output<Schema>) => void,
) {
  const [invalid, setInvalid] = useState<Record<string, string[] | undefined> | null>(null)

  const check = (form: HTMLFormElement) => schema.safeParse(Object.fromEntries(new FormData(form)))

  function onSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    const result = check(event.currentTarget)
    setInvalid(result.success ? null : z.flattenError(result.error).fieldErrors)
    if (result.success) onValid(result.data)
  }

  function onChange(event: SyntheticEvent<HTMLFormElement>) {
    if (!invalid) return
    const result = check(event.currentTarget)
    setInvalid(result.success ? {} : z.flattenError(result.error).fieldErrors)
  }

  function errorFor(field: keyof z.input<Schema> & string) {
    if (invalid) return invalid[field]?.[0]
    return submitError instanceof ApiError ? submitError.fieldErrors[field] : undefined
  }

  return { formProps: { onSubmit, onChange, noValidate: true }, errorFor }
}
