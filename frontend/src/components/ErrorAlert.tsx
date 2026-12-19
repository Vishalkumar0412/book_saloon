export function ErrorAlert({ error }: { error: Error | null }) {
  if (!error) return null
  return (
    <div role="alert" className="alert alert-error alert-soft text-danger">
      {error.message}
    </div>
  )
}
