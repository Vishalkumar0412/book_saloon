import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { z } from 'zod'
import { api } from '../lib/api'
import { showToast } from '../lib/toast'
import {
  auditLogSchema,
  dashboardSchema,
  migrationSchema,
  pageOf,
  type Reference,
  shopSchema,
  shopSummarySchema,
  userSchema,
} from './schemas'

type Params = Record<string, string | number>

/** Leaves out empty filters. */
function withParams(path: string, params: Params) {
  const filled = Object.entries(params).filter(([, value]) => value !== '')
  return `${path}?${new URLSearchParams(filled.map(([key, value]) => [key, String(value)]))}`
}

// Every key starts with "admin", so useChange can refresh them all

export const useDashboard = () =>
  useQuery({ queryKey: ['admin', 'dashboard'], queryFn: () => api('/admin/dashboard', dashboardSchema) })

export const useMigrations = () =>
  useQuery({
    queryKey: ['admin', 'migrations'],
    queryFn: () => api('/admin/migrations', z.array(migrationSchema)),
  })

export const useShop = (id: string) =>
  useQuery({ queryKey: ['admin', 'shop', id], queryFn: () => api(`/admin/shops/${id}`, shopSchema) })

export const useShops = (params: Params) => useList('/admin/shops', shopSummarySchema, params)
export const useUsers = (params: Params) => useList('/admin/users', userSchema, params)
export const useAuditLogs = (params: Params) => useList('/admin/audit-logs', auditLogSchema, params)

function useList<Item extends z.ZodType>(path: string, item: Item, params: Params) {
  return useQuery({
    queryKey: ['admin', path, params],
    queryFn: () => api(withParams(path, params), pageOf(item)),
    // Keep showing the old page while the next one loads
    placeholderData: keepPreviousData,
  })
}

export type PickerSource = 'owners' | 'shops'

/** The first matches for a Picker. */
export function usePickerOptions(source: PickerSource, search: string) {
  return useQuery({
    queryKey: ['admin', 'picker', source, search],
    queryFn: async (): Promise<Reference[]> => {
      const params = { search, size: 8 }
      if (source === 'shops') {
        return (await api(withParams('/admin/shops', params), pageOf(shopSummarySchema))).items
      }
      const owners = await api(withParams('/admin/users', { ...params, role: 'SHOP_OWNER' }), pageOf(userSchema))
      return owners.items.map(({ id, fullName, mobileNumber, email }) => ({
        id,
        name: fullName ?? mobileNumber ?? email ?? id,
      }))
    },
    placeholderData: keepPreviousData,
  })
}

export interface Change {
  method: 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  /** Below /admin, e.g. "/shops". */
  path: string
  body?: unknown
  /** Shown once it has worked, e.g. "Shop approved". */
  done: string
}

/** Any create, update or delete. Stays pending until the data on screen is fresh again. */
export function useChange() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ method, path, body }: Change) => api(`/admin${path}`, z.unknown(), { method, body }),
    onSuccess: async (_, { done }) => {
      await queryClient.invalidateQueries({ queryKey: ['admin'] })
      showToast(done)
    },
  })
}

/** Approves, rejects, activates or deactivates a shop. */
export const changeStatus = (shopId: string, status: 'ACTIVE' | 'INACTIVE', done: string): Change => ({
  method: 'PATCH',
  path: `/shops/${shopId}/status`,
  body: { status },
  done,
})
