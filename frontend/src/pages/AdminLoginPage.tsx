import { Link } from 'react-router'
import { adminFormSchema, useAdminLogin } from '../auth/queries'
import { AuthCard } from '../components/AuthCard'
import { ErrorAlert } from '../components/ErrorAlert'
import { Field } from '../components/Field'
import { SubmitButton } from '../components/SubmitButton'
import { useZodForm } from '../lib/form'

export function AdminLoginPage() {
  const login = useAdminLogin()
  const { formProps, errorFor } = useZodForm(adminFormSchema, login.error, (values) => login.mutate(values))
  return (
    <AuthCard title="Admin login">
      <form {...formProps} className="grid gap-4">
        <ErrorAlert error={login.error} />
        <Field label="Email" name="email" type="email" autoComplete="username" error={errorFor('email')} />
        <Field
          label="Password"
          name="password"
          type="password"
          autoComplete="current-password"
          error={errorFor('password')}
        />
        <SubmitButton pending={login.isPending}>Log in</SubmitButton>
      </form>
      <Link to="/login" className="link text-center text-sm">
        Not an admin? Log in here
      </Link>
    </AuthCard>
  )
}
