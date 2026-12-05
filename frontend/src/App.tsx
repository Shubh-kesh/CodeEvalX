import { HealthPanel } from './features/health/HealthPanel'

/**
 * App is intentionally tiny: it composes features, it does not implement them.
 * As the product grows, App becomes a shell around routing.
 */
export default function App() {
  return (
    <div className="page">
      <header className="page__header">
        <p className="eyebrow">CodeEvalX</p>
        <h1>Bootstrap complete</h1>
        <p className="muted">
          Browser → Spring Boot API → PostgreSQL. If both rows below are green, all three
          tiers are connected.
        </p>
      </header>

      <HealthPanel />

      <footer className="page__footer">
        <p className="muted">
          Milestone 0 · <code>GET /api/health</code>
        </p>
      </footer>
    </div>
  )
}
