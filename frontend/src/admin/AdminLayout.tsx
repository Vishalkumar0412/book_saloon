import { Database, LayoutDashboard, LogOut, Menu, ScrollText, Store, Users } from 'lucide-react'
import { useState } from 'react'
import { Link, NavLink, Outlet, ScrollRestoration } from 'react-router'
import { useLogout } from '../auth/queries'
import { useSession } from '../auth/session'
import { Logo } from '../components/Logo'
import { ThemeControls } from '../components/ThemeControls'
import { Toaster } from '../components/Toaster'
import { useDashboard } from './queries'

const LINKS = [
  { to: '/', label: 'Dashboard', Icon: LayoutDashboard },
  { to: '/shops', label: 'Shops', Icon: Store },
  { to: '/users', label: 'Users', Icon: Users },
  { to: '/audit-logs', label: 'Audit log', Icon: ScrollText },
  { to: '/migrations', label: 'Migrations', Icon: Database },
]

/** The menu is always visible on large screens and opens with a button on small ones. */
export function AdminLayout() {
  const [menuOpen, setMenuOpen] = useState(false)
  const logout = useLogout()
  const user = useSession()?.user
  const waiting = useDashboard().data?.shopsByStatus.PENDING ?? 0
  return (
    <div className="drawer lg:drawer-open">
      {/* daisyUI opens the drawer while this is checked; the Menu button controls it */}
      <input type="checkbox" className="drawer-toggle" checked={menuOpen} readOnly tabIndex={-1} aria-hidden />
      <div className="drawer-content min-h-dvh bg-base-200">
        <header className="sticky top-0 z-10 flex items-center justify-between bg-neutral px-3 py-2 text-neutral-content lg:hidden">
          <button
            type="button"
            className="grid size-10 cursor-pointer place-items-center rounded-field hover:bg-current/15"
            aria-label="Menu"
            aria-expanded={menuOpen}
            onClick={() => setMenuOpen(true)}
          >
            <Menu className="size-6" />
          </button>
          <Logo />
          <ThemeControls />
        </header>
        <main className="mx-auto grid max-w-6xl gap-6 p-4 sm:p-6 lg:p-8">
          <Outlet />
        </main>
      </div>
      <div className="drawer-side z-20">
        <button
          type="button"
          className="drawer-overlay lg:hidden"
          aria-label="Close menu"
          onClick={() => setMenuOpen(false)}
        />
        <div className="flex min-h-full w-64 flex-col gap-8 bg-neutral p-4 text-neutral-content">
          <Link to="/" className="px-3 pt-3" onClick={() => setMenuOpen(false)}>
            <Logo />
          </Link>
          <nav aria-label="Main" className="grid flex-1 content-start gap-1">
            {LINKS.map(({ to, label, Icon }) => (
              <NavLink
                key={to}
                to={to}
                end={to === '/'}
                className={({ isActive }) =>
                  `flex items-center gap-3 rounded-field px-3 py-2.5 font-medium ${
                    isActive ? 'bg-primary text-primary-content' : 'hover:bg-neutral-content/10'
                  }`
                }
                onClick={() => setMenuOpen(false)}
              >
                <Icon className="size-5" />
                {label}
                {to === '/shops' && waiting > 0 && (
                  <span className="ml-auto rounded-full bg-secondary px-2 text-sm font-bold text-secondary-content">
                    {waiting}
                    <span className="sr-only"> waiting</span>
                  </span>
                )}
              </NavLink>
            ))}
          </nav>
          <div className="grid gap-3 border-t border-neutral-content/20 pt-4">
            <span className="px-3 text-sm break-words">{user?.fullName ?? user?.email}</span>
            <div className="flex items-center justify-between">
              <button
                type="button"
                className="flex cursor-pointer items-center gap-3 rounded-field px-3 py-2 font-medium hover:bg-neutral-content/10"
                onClick={logout}
              >
                <LogOut className="size-5" />
                Log out
              </button>
              <ThemeControls />
            </div>
          </div>
        </div>
      </div>
      <Toaster />
      <ScrollRestoration />
    </div>
  )
}
