import { useState } from 'react'
import { Link, NavLink, Outlet } from 'react-router'
import { useLogout } from '../auth/queries'
import { useSession } from '../auth/session'

const LINKS = [
  { to: '/', label: 'Dashboard' },
  { to: '/shops', label: 'Shops' },
  { to: '/users', label: 'Users' },
  { to: '/audit-logs', label: 'Audit log' },
  { to: '/migrations', label: 'Migrations' },
]

/** The menu is always visible on large screens and opens with a button on small ones. */
export function AdminLayout() {
  const [menuOpen, setMenuOpen] = useState(false)
  const logout = useLogout()
  const user = useSession()?.user
  return (
    <div className="drawer lg:drawer-open">
      {/* daisyUI opens the drawer while this is checked; the Menu button controls it */}
      <input type="checkbox" className="drawer-toggle" checked={menuOpen} readOnly tabIndex={-1} aria-hidden />
      <div className="drawer-content min-h-dvh bg-base-200">
        <header className="navbar bg-base-100 px-4 shadow-sm lg:hidden">
          <button type="button" className="btn btn-ghost" aria-expanded={menuOpen} onClick={() => setMenuOpen(true)}>
            Menu
          </button>
          <span className="flex-1 text-center font-bold text-primary">BookSaloon</span>
        </header>
        <main className="mx-auto grid max-w-6xl gap-6 p-4 sm:p-6">
          <Outlet />
        </main>
      </div>
      <div className="drawer-side z-10">
        <button
          type="button"
          className="drawer-overlay lg:hidden"
          aria-label="Close menu"
          onClick={() => setMenuOpen(false)}
        />
        <div className="flex min-h-full w-60 flex-col gap-4 bg-base-100 p-4">
          <Link to="/" className="px-3 pt-2 text-xl font-bold text-primary" onClick={() => setMenuOpen(false)}>
            BookSaloon
          </Link>
          <nav aria-label="Main" className="flex-1">
            <ul className="menu w-full gap-1 p-0 text-base">
              {LINKS.map(({ to, label }) => (
                <li key={to}>
                  <NavLink
                    to={to}
                    end={to === '/'}
                    className={({ isActive }) => (isActive ? 'menu-active' : '')}
                    onClick={() => setMenuOpen(false)}
                  >
                    {label}
                  </NavLink>
                </li>
              ))}
            </ul>
          </nav>
          <div className="grid gap-2 border-t border-base-300 pt-4 text-sm">
            <span className="px-3 break-words">{user?.fullName ?? user?.email}</span>
            <button type="button" className="btn btn-ghost btn-sm justify-start" onClick={logout}>
              Log out
            </button>
          </div>
        </div>
      </div>
    </div>
  )
}
