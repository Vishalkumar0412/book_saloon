interface PaginationProps {
  page: number
  totalPages: number
  totalItems: number
  onChange: (page: number) => void
}

export function Pagination({ page, totalPages, totalItems, onChange }: PaginationProps) {
  if (totalItems === 0) return null
  return (
    <nav aria-label="Pages" className="flex items-center justify-between gap-2 text-sm">
      <span>
        Page {page + 1} of {totalPages} ({totalItems} in total)
      </span>
      <div className="join">
        <button type="button" className="btn join-item btn-sm" disabled={page === 0} onClick={() => onChange(page - 1)}>
          Previous
        </button>
        <button
          type="button"
          className="btn join-item btn-sm"
          disabled={page + 1 >= totalPages}
          onClick={() => onChange(page + 1)}
        >
          Next
        </button>
      </div>
    </nav>
  )
}
