import { type ComponentProps, type ReactNode, useId } from 'react'
import { humanize } from '../lib/format'

interface FieldProps {
  label: string
  error?: string
}

interface InputProps extends FieldProps, ComponentProps<'input'> {
  /** Fixed text shown before the input, e.g. "+91". */
  prefix?: string
}

export function Field({ label, error, prefix, ...input }: InputProps) {
  const id = useId()
  return (
    <FieldFrame id={id} label={label} error={error}>
      <div className={`input w-full ${error ? 'input-error' : ''}`}>
        {prefix && <span className="label">{prefix}</span>}
        <input {...describe(id, error)} {...input} />
      </div>
    </FieldFrame>
  )
}

export function TextAreaField({ label, error, ...textarea }: FieldProps & ComponentProps<'textarea'>) {
  const id = useId()
  return (
    <FieldFrame id={id} label={label} error={error}>
      <textarea
        className={`textarea w-full ${error ? 'textarea-error' : ''}`}
        rows={3}
        {...describe(id, error)}
        {...textarea}
      />
    </FieldFrame>
  )
}

interface SelectProps extends FieldProps, ComponentProps<'select'> {
  options: readonly string[]
  /** The empty choice, e.g. "All statuses". */
  placeholder?: string
}

export function SelectField({ label, error, options, placeholder, ...select }: SelectProps) {
  const id = useId()
  return (
    <FieldFrame id={id} label={label} error={error}>
      <select className={`select w-full ${error ? 'select-error' : ''}`} {...describe(id, error)} {...select}>
        {placeholder && <option value="">{placeholder}</option>}
        {options.map((option) => (
          <option key={option} value={option}>
            {humanize(option)}
          </option>
        ))}
      </select>
    </FieldFrame>
  )
}

interface CheckboxesProps extends FieldProps {
  name: string
  options: readonly string[]
  defaultValue: readonly string[]
  onToggle?: (option: string, checked: boolean) => void
}

/** Choose any number of options. The form's schema needs a list for this field. */
export function CheckboxesField({ label, error, name, options, defaultValue, onToggle }: CheckboxesProps) {
  const id = useId()
  return (
    <fieldset className="fieldset">
      <legend className="fieldset-legend">{label}</legend>
      <div className="flex flex-wrap gap-x-6 gap-y-3 py-1">
        {options.map((option) => (
          <label key={option} className="flex cursor-pointer items-center gap-2 text-base">
            <input
              type="checkbox"
              className="checkbox checkbox-primary"
              name={name}
              value={option}
              defaultChecked={defaultValue.includes(option)}
              onChange={(event) => onToggle?.(option, event.currentTarget.checked)}
              aria-invalid={!!error}
              aria-describedby={error && `${id}-error`}
            />
            {humanize(option)}
          </label>
        ))}
      </div>
      {error && (
        <p id={`${id}-error`} className="text-danger">
          {error}
        </p>
      )}
    </fieldset>
  )
}

export function FieldFrame({ id, label, error, children }: FieldProps & { id: string; children: ReactNode }) {
  return (
    <div className="fieldset">
      <label className="fieldset-legend" htmlFor={id}>
        {label}
      </label>
      {children}
      {error && (
        <p id={`${id}-error`} className="text-danger">
          {error}
        </p>
      )}
    </div>
  )
}

const describe = (id: string, error?: string) => ({
  id,
  'aria-invalid': !!error,
  'aria-describedby': error && `${id}-error`,
})
