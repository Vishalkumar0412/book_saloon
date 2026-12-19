/** The first letter of a name, as a colored tile. */
export function Avatar({ name }: { name: string }) {
  return (
    <span
      aria-hidden
      className="grid size-10 shrink-0 place-items-center rounded-field bg-neutral font-display text-lg font-bold text-neutral-content"
    >
      {[...name][0]?.toUpperCase()}
    </span>
  )
}
