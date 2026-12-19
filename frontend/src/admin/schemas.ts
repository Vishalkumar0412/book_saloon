import { z } from 'zod'

export const ROLES = ['ADMIN', 'SHOP_OWNER', 'STAFF', 'CUSTOMER'] as const
/** Admin accounts are managed in the database only. */
export const EDITABLE_ROLES = ['SHOP_OWNER', 'STAFF', 'CUSTOMER'] as const
export const USER_STATUSES = ['ACTIVE', 'SUSPENDED', 'DELETED'] as const
export const SHOP_STATUSES = ['PENDING', 'ACTIVE', 'INACTIVE', 'DELETED'] as const
export const SHOP_CATEGORIES = ['SALON', 'BARBER_SHOP', 'BEAUTY_PARLOUR', 'SPA', 'NAIL_STUDIO'] as const
export const SHOP_TYPES = ['MEN', 'WOMEN', 'UNISEX'] as const
export const SERVICE_STATUSES = ['ACTIVE', 'INACTIVE'] as const
export const AUDIT_ACTIONS = ['CREATED', 'UPDATED', 'DELETED', 'LOGIN'] as const
export const AUDIT_TYPES = ['User', 'Shop', 'Address', 'ShopTiming', 'ShopServiceEntity', 'ShopImage'] as const
export const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'] as const

// ---- Backend responses ----

const referenceSchema = z.object({ id: z.uuid(), name: z.string() })
export type Reference = z.infer<typeof referenceSchema>

export const pageOf = <Item extends z.ZodType>(item: Item) =>
  z.object({ items: z.array(item), page: z.number(), totalItems: z.number(), totalPages: z.number() })

export const userSchema = z.object({
  id: z.uuid(),
  fullName: z.string().nullable(),
  email: z.string().nullable(),
  isEmailVerified: z.boolean(),
  mobileNumber: z.string().nullable(),
  isMobileVerified: z.boolean(),
  role: z.enum(ROLES),
  status: z.enum(USER_STATUSES),
  shop: referenceSchema.nullable(),
  createdAt: z.string(),
})
export type User = z.infer<typeof userSchema>

export const shopSummarySchema = z.object({
  id: z.uuid(),
  name: z.string(),
  category: z.enum(SHOP_CATEGORIES),
  shopType: z.enum(SHOP_TYPES),
  status: z.enum(SHOP_STATUSES),
  isOpen: z.boolean(),
  city: z.string(),
  contactNumber: z.string(),
  owner: referenceSchema,
  createdAt: z.string(),
})

const timingSchema = z.object({
  dayOfWeek: z.enum(DAYS),
  isClosed: z.boolean(),
  opensAt: z.string().nullable(),
  closesAt: z.string().nullable(),
})
export type Timing = z.infer<typeof timingSchema>

const serviceSchema = z.object({
  id: z.uuid(),
  name: z.string(),
  description: z.string().nullable(),
  price: z.number(),
  durationMinutes: z.number(),
  status: z.enum(SERVICE_STATUSES),
})
export type ShopService = z.infer<typeof serviceSchema>

export const shopSchema = shopSummarySchema.omit({ city: true }).extend({
  description: z.string().nullable(),
  email: z.string().nullable(),
  parentShop: referenceSchema.nullable(),
  address: z.object({
    line1: z.string(),
    line2: z.string().nullable(),
    city: z.string(),
    state: z.string(),
    postalCode: z.string(),
    country: z.string(),
  }),
  timings: z.array(timingSchema),
  services: z.array(serviceSchema),
  images: z.array(z.object({ id: z.uuid(), imageUrl: z.string(), displayOrder: z.number() })),
  staff: z.array(referenceSchema),
  branches: z.array(referenceSchema),
})
export type Shop = z.infer<typeof shopSchema>

export const auditLogSchema = z.object({
  id: z.uuid(),
  actor: z.string(),
  action: z.enum(AUDIT_ACTIONS),
  entityType: z.string(),
  entityId: z.uuid(),
  changes: z.record(z.string(), z.unknown()).nullable(),
  createdAt: z.string(),
})

export const migrationSchema = z.object({
  // Missing for repeatable migrations
  version: z.string().nullable(),
  description: z.string(),
  script: z.string(),
  state: z.string(),
  installedOn: z.string().nullable(),
  installedBy: z.string().nullable(),
  executionTimeMs: z.number().nullable(),
})

export const dashboardSchema = z.object({
  shopsByStatus: z.object({ PENDING: z.number(), ACTIVE: z.number(), INACTIVE: z.number() }),
  usersByRole: z.object({ ADMIN: z.number(), SHOP_OWNER: z.number(), STAFF: z.number(), CUSTOMER: z.number() }),
  suspendedUsers: z.number(),
})

// ---- Forms. An empty optional field is sent as null. ----

const required = (max: number, message: string) => z.string().trim().min(1, message).max(max)
const optional = (max: number) =>
  z
    .string()
    .trim()
    .max(max)
    .transform((value) => value || null)
const optionalEmail = optional(255).pipe(z.email('Enter a valid email').nullable())

export const userFormSchema = z
  .object({
    fullName: required(150, 'Enter a name'),
    email: optionalEmail,
    mobileNumber: optional(16).pipe(
      z
        .string()
        .regex(/^\+[1-9]\d{9,14}$/, 'Include the country code, e.g. +919876543210')
        .nullable(),
    ),
    role: z.enum(EDITABLE_ROLES, 'Choose a role'),
    // Missing unless the role is STAFF
    shopId: z.string().optional(),
  })
  .refine((user) => user.email || user.mobileNumber, {
    path: ['email'],
    message: 'Enter an email or a mobile number, so the user can log in',
  })
  .refine((user) => user.role !== 'STAFF' || user.shopId, { path: ['shopId'], message: 'Choose a shop' })

// Address field names match the backend's error keys, e.g. "address.city"
export const shopFormSchema = z.object({
  name: required(150, 'Enter the shop name'),
  description: optional(2000),
  email: optionalEmail,
  contactNumber: z
    .string()
    .trim()
    .regex(/^[0-9+][0-9 -]{5,19}$/, 'Enter a valid phone number'),
  category: z.enum(SHOP_CATEGORIES, 'Choose a category'),
  shopType: z.enum(SHOP_TYPES, 'Choose a type'),
  ownerId: z.string().min(1, 'Choose an owner'),
  parentShopId: optional(36),
  'address.line1': required(255, 'Enter the address'),
  'address.line2': optional(255),
  'address.city': required(100, 'Enter the city'),
  'address.state': required(100, 'Enter the state'),
  'address.postalCode': required(20, 'Enter the PIN code'),
  'address.country': required(100, 'Enter the country'),
})

export function toShopRequest(form: z.output<typeof shopFormSchema>) {
  const { name, description, email, contactNumber, category, shopType, ownerId, parentShopId } = form
  return {
    name,
    description,
    email,
    contactNumber,
    category,
    shopType,
    ownerId,
    parentShopId,
    address: {
      line1: form['address.line1'],
      line2: form['address.line2'],
      city: form['address.city'],
      state: form['address.state'],
      postalCode: form['address.postalCode'],
      country: form['address.country'],
    },
  }
}

export const serviceFormSchema = z.object({
  name: required(150, 'Enter the service name'),
  description: optional(2000),
  price: z
    .string()
    .trim()
    .regex(/^\d{1,8}(\.\d{1,2})?$/, 'Enter a price, e.g. 250 or 250.50')
    .transform(Number),
  durationMinutes: z
    .string()
    .trim()
    .regex(/^\d+$/, 'Enter the minutes')
    .transform(Number)
    .pipe(z.number().min(1, 'Enter at least 1 minute').max(1440, 'Enter at most 1440 minutes')),
  status: z.enum(SERVICE_STATUSES),
})

export const imageFormSchema = z.object({
  imageUrl: z
    .string()
    .trim()
    .max(1000)
    .regex(/^https?:\/\/\S+$/, 'Enter a link starting with http:// or https://'),
})
