import { useSyncExternalStore } from 'react'
import { z } from 'zod'

// "salon" and "salon-night" are ours, see index.css. The rest come with daisyUI.
export const LIGHT_THEMES = [
  'salon',
  'light',
  'acid',
  'autumn',
  'bumblebee',
  'caramellatte',
  'cmyk',
  'corporate',
  'cupcake',
  'cyberpunk',
  'emerald',
  'fantasy',
  'garden',
  'lemonade',
  'lofi',
  'nord',
  'pastel',
  'retro',
  'silk',
  'valentine',
  'winter',
  'wireframe',
] as const
export const DARK_THEMES = [
  'salon-night',
  'dark',
  'abyss',
  'aqua',
  'black',
  'business',
  'coffee',
  'dim',
  'dracula',
  'forest',
  'halloween',
  'luxury',
  'night',
  'sunset',
  'synthwave',
] as const

/** One favourite theme for each mode, so switching to dark and back returns to the same look. */
const choiceSchema = z.object({
  mode: z.enum(['system', 'light', 'dark']).catch('system'),
  light: z.enum(LIGHT_THEMES).catch('salon'),
  dark: z.enum(DARK_THEMES).catch('salon-night'),
})
type ThemeChoice = z.infer<typeof choiceSchema>

// index.html reads this too, to set the theme before the first paint
const STORAGE_KEY = 'booksaloon.theme'
const deviceIsDark = window.matchMedia('(prefers-color-scheme: dark)')
const listeners = new Set<() => void>()
let state = read()

function read() {
  let saved: unknown
  try {
    saved = JSON.parse(localStorage.getItem(STORAGE_KEY) ?? '{}')
  } catch {
    saved = {}
  }
  const choice = choiceSchema.catch({ mode: 'system', light: 'salon', dark: 'salon-night' }).parse(saved)
  const isDark = choice.mode === 'dark' || (choice.mode === 'system' && deviceIsDark.matches)
  return { ...choice, isDark, active: isDark ? choice.dark : choice.light }
}

function refresh() {
  state = read()
  document.documentElement.dataset.theme = state.active
  listeners.forEach((listener) => listener())
}

// Follow the device, and changes made in other tabs
deviceIsDark.addEventListener('change', refresh)
window.addEventListener('storage', refresh)
refresh()

export function setTheme(change: Partial<ThemeChoice>) {
  const { mode, light, dark } = { ...state, ...change }
  localStorage.setItem(STORAGE_KEY, JSON.stringify({ mode, light, dark }))
  refresh()
}

export const useTheme = () => useSyncExternalStore(subscribe, () => state)

function subscribe(listener: () => void) {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}
