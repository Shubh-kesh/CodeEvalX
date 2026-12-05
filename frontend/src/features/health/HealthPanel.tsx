import { useEffect, useState } from 'react'
import { fetchHealth, type Health } from '../../api/health'
import { ApiError } from '../../api/client'

/**
 * A discriminated union: the panel is always in exactly one of these states.
 * TypeScript then forces us to handle all three — no "forgot the error case" bugs.
 */
type State =
  | { kind: 'loading' }
  | { kind: 'ok'; health: Health }
  | { kind: 'error'; message: string }

const POLL_INTERVAL_MS = 5000

export function HealthPanel() {
  const [state, setState] = useState<State>({ kind: 'loading' })
  // Bumping this re-runs the effect below — the React way to say "fetch again".
  const [reloadToken, setReloadToken] = useState(0)

  useEffect(() => {
    // Guards against updating state after the component is gone.
    let cancelled = false

    async function check() {
      try {
        const health = await fetchHealth()
        if (!cancelled) setState({ kind: 'ok', health })
      } catch (error) {
        if (cancelled) return
        const message =
          error instanceof ApiError ? error.message : 'Something unexpected happened.'
        setState({ kind: 'error', message })
      }
    }

    void check()
    const timer = window.setInterval(() => void check(), POLL_INTERVAL_MS)

    return () => {
      cancelled = true
      window.clearInterval(timer)
    }
  }, [reloadToken])

  return (
    <section className="panel" aria-live="polite">
      <header className="panel__header">
        <h2>System status</h2>
        <button
          type="button"
          className="button"
          onClick={() => setReloadToken((token) => token + 1)}
        >
          Refresh
        </button>
      </header>

      {state.kind === 'loading' && <p className="muted">Checking…</p>}

      {state.kind === 'error' && (
        <div className="alert" role="alert">
          <strong>API unreachable</strong>
          <p>{state.message}</p>
        </div>
      )}

      {state.kind === 'ok' && (
        <>
          <ul className="status-list">
            <StatusRow label="API" status={state.health.api} />
            <StatusRow label="Database" status={state.health.database} />
          </ul>
          <p className="muted">Running version {state.health.version}</p>
        </>
      )}
    </section>
  )
}

function StatusRow({ label, status }: { label: string; status: string }) {
  const ok = status === 'UP'
  return (
    <li className="status-row">
      <span>{label}</span>
      <span className={ok ? 'badge badge--up' : 'badge badge--down'}>
        {ok ? '✅ UP' : '⛔ DOWN'}
      </span>
    </li>
  )
}
