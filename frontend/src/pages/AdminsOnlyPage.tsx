import { useLogout } from '../auth/queries'
import { AuthCard } from '../components/AuthCard'

/** What every other role sees after login. */
export function AdminsOnlyPage() {
  const logout = useLogout()
  return (
    <AuthCard title="You are logged in">
      <p>This panel is for admins only. There is nothing here for your account yet.</p>
      <button type="button" className="btn" onClick={logout}>
        Log out
      </button>
    </AuthCard>
  )
}
