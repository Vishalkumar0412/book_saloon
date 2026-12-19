import { Link } from 'react-router'

export function NotFoundPage() {
  return (
    <main className="grid min-h-dvh place-content-center gap-4 bg-base-200 p-4 text-center">
      <h1 className="text-2xl font-bold">Page not found</h1>
      <Link to="/" className="btn btn-primary">
        Go to home
      </Link>
    </main>
  )
}
