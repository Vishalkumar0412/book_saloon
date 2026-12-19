const dateTime = new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium', timeStyle: 'short' })
const date = new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium' })
const rupees = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', minimumFractionDigits: 0 })

export const formatDateTime = (iso: string) => dateTime.format(new Date(iso))
export const formatDate = (iso: string) => date.format(new Date(iso))
export const formatPrice = (price: number) => rupees.format(price)
/** "09:00:00" to "09:00" */
export const formatTime = (time: string) => time.slice(0, 5)

/** What the audit log calls a record, e.g. "ShopServiceEntity" to "Shop service" */
export const recordName = (entityType: string) => humanize(entityType.replace(/Entity$/, ''))

/** "BARBER_SHOP" and "barberShop" to "Barber shop" */
export function humanize(value: string) {
  const words = value === value.toUpperCase() ? value : value.replace(/([a-z])([A-Z])/g, '$1 $2')
  const text = words.replaceAll('_', ' ').toLowerCase()
  return text.charAt(0).toUpperCase() + text.slice(1)
}
