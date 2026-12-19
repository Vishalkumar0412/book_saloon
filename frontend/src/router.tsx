import { createBrowserRouter, Navigate } from 'react-router'
import { AdminLayout } from './admin/AdminLayout'
import { AuditLogPage } from './admin/AuditLogPage'
import { DashboardPage } from './admin/DashboardPage'
import { MigrationsPage } from './admin/MigrationsPage'
import { EditShopPage, NewShopPage } from './admin/ShopFormPage'
import { ShopPage } from './admin/ShopPage'
import { ShopsPage } from './admin/ShopsPage'
import { UsersPage } from './admin/UsersPage'
import { GuestOnly, RequireAdmin } from './auth/guards'
import { AdminLoginPage } from './pages/AdminLoginPage'
import { LoginPage } from './pages/LoginPage'
import { NotFoundPage } from './pages/NotFoundPage'

export const router = createBrowserRouter([
  {
    element: <GuestOnly />,
    children: [
      { path: '/admin/login', element: <AdminLoginPage /> },
      { path: '/login', element: <LoginPage /> },
    ],
  },
  {
    element: <RequireAdmin />,
    children: [
      {
        element: <AdminLayout />,
        children: [
          { path: '/', element: <DashboardPage /> },
          { path: '/shops', element: <ShopsPage /> },
          { path: '/shops/new', element: <NewShopPage /> },
          { path: '/shops/:id', element: <ShopPage /> },
          { path: '/shops/:id/edit', element: <EditShopPage /> },
          { path: '/users', element: <UsersPage /> },
          { path: '/audit-logs', element: <AuditLogPage /> },
          { path: '/migrations', element: <MigrationsPage /> },
        ],
      },
    ],
  },
  { path: '/admin', element: <Navigate to="/" replace /> },
  { path: '*', element: <NotFoundPage /> },
])
