import { Navigate, Outlet, useLocation } from 'react-router'
import { AdminsOnlyPage } from '../pages/AdminsOnlyPage'
import { useSession } from './session'

/** Wraps the admin panel. This only decides what to show: the backend checks the roles on every request. */
export function RequireAdmin() {
  const session = useSession()
  const location = useLocation()
  if (!session) {
    return <Navigate to="/admin/login" replace state={{ from: location.pathname + location.search }} />
  }
  return session.user.roles.includes('ADMIN') ? <Outlet /> : <AdminsOnlyPage />
}

/** Wraps the login pages: once logged in, goes back to the page that asked for login. */
export function GuestOnly() {
  const session = useSession()
  const { state } = useLocation()
  return session ? <Navigate to={state?.from ?? '/'} replace /> : <Outlet />
}
