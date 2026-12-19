import type { SubmitEvent, SyntheticEvent } from 'react'
import { useState } from 'react'
import { z } from 'zod'
import { ApiError } from './api'

/** The values by field name. Lists in the schema get every ticked checkbox with that name. */
function readForm(schema: z.ZodObject, form: HTMLFormElement) {
  const data = new FormData(form)
  const values: Record<string, unknown> = Object.fromEntries(data)
  for (const [name, field] of Object.entries(schema.shape)) {
    if (field instanceof z.ZodArray) values[name] = data.getAll(name)
  }
  return values
}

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

  const check = (form: HTMLFormElement) => schema.safeParse(readForm(schema, form))

  function onSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = event.currentTarget
    const result = check(form)
    setInvalid(result.success ? null : z.flattenError(result.error).fieldErrors)
    if (result.success) {
      onValid(result.data)
    } else {
      // Once the errors are on screen, go to the first one
      requestAnimationFrame(() => form.querySelector<HTMLElement>('[aria-invalid=true]')?.focus())
    }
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
