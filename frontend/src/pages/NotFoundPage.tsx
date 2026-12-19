import { Link } from 'react-router'
import { EmptyState } from '../components/EmptyState'

export function NotFoundPage() {
  return (
    <main className="grid min-h-dvh place-content-center bg-base-100">
      <EmptyState text="Page not found">
        <Link to="/" className="btn btn-primary">
          Go to home
        </Link>
      </EmptyState>
    </main>
  )
}
