import { Check, Monitor, Moon, Palette, Sun } from 'lucide-react'
import { useState } from 'react'
import { humanize } from '../lib/format'
import { DARK_THEMES, LIGHT_THEMES, setTheme, useTheme } from '../lib/theme'
import { Modal } from './Modal'

const MODES = [
  { mode: 'light', label: 'Light', Icon: Sun },
  { mode: 'dark', label: 'Dark', Icon: Moon },
  { mode: 'system', label: 'Same as device', Icon: Monitor },
] as const

/** A quick light/dark switch, and a button to choose any theme. Takes its color from the parent. */
export function ThemeControls() {
  const { isDark } = useTheme()
  const [choosing, setChoosing] = useState(false)
  const button = 'grid size-10 cursor-pointer place-items-center rounded-field hover:bg-current/15'
  return (
    <div className="flex gap-1">
      <button
        type="button"
        className={button}
        aria-label={isDark ? 'Switch to light mode' : 'Switch to dark mode'}
        onClick={() => setTheme({ mode: isDark ? 'light' : 'dark' })}
      >
        {isDark ? <Sun className="size-5" /> : <Moon className="size-5" />}
      </button>
      <button type="button" className={button} aria-label="Change theme" onClick={() => setChoosing(true)}>
        <Palette className="size-5" />
      </button>
      {choosing && <ThemePicker onClose={() => setChoosing(false)} />}
    </div>
  )
}

function ThemePicker({ onClose }: { onClose: () => void }) {
  const theme = useTheme()
  return (
    <Modal title="Choose a theme" onClose={onClose} closeLabel="Done" className="max-w-3xl">
      <div className="join w-full">
        {MODES.map(({ mode, label, Icon }) => (
          <button
            key={mode}
            type="button"
            className={`btn join-item flex-1 ${theme.mode === mode ? 'btn-primary' : ''}`}
            aria-pressed={theme.mode === mode}
            onClick={() => setTheme({ mode })}
          >
            <Icon className="size-4" />
            {label}
          </button>
        ))}
      </div>
      <ThemeGrid title="Light themes" names={LIGHT_THEMES} onPick={(light) => setTheme({ light, mode: 'light' })} />
      <ThemeGrid title="Dark themes" names={DARK_THEMES} onPick={(dark) => setTheme({ dark, mode: 'dark' })} />
    </Modal>
  )
}

interface ThemeGridProps<Name extends string> {
  title: string
  names: readonly Name[]
  onPick: (name: Name) => void
}

function ThemeGrid<Name extends string>({ title, names, onPick }: ThemeGridProps<Name>) {
  const { active } = useTheme()
  return (
    <section className="grid gap-2">
      <h3 className="font-semibold">{title}</h3>
      <div className="grid grid-cols-2 gap-2 sm:grid-cols-3 md:grid-cols-4">
        {names.map((name) => (
          // data-theme makes each button show its own colors
          <button
            key={name}
            type="button"
            data-theme={name}
            aria-pressed={name === active}
            className="grid cursor-pointer gap-2 rounded-box border border-base-300 bg-base-100 p-3 text-left text-sm font-medium text-base-content outline-offset-2 outline-primary hover:border-primary aria-pressed:outline-2"
            onClick={() => onPick(name)}
          >
            <span className="flex items-center justify-between gap-1">
              {humanize(name.replace('-', '_'))}
              {name === active && <Check className="size-4" />}
            </span>
            <span className="flex gap-1" aria-hidden>
              {['bg-primary', 'bg-secondary', 'bg-accent', 'bg-neutral'].map((color) => (
                <span key={color} className={`h-4 flex-1 rounded-sm ${color}`} />
              ))}
            </span>
          </button>
        ))}
      </div>
    </section>
  )
}
