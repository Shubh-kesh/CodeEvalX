/**
 * The only place in the app that knows how to talk HTTP.
 *
 * Components must never call `fetch` directly. If every component fetched on its own,
 * changing the base URL, adding a header, or handling a timeout would mean editing
 * dozens of files. One client = one place to change.
 */

/** Empty string means "same origin", which the Vite dev proxy forwards to :8080. */
const BASE_URL: string = import.meta.env.VITE_API_BASE_URL ?? ''

export class ApiError extends Error {
  status?: number

  constructor(message: string, status?: number) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

/** GET a JSON resource and return it typed. Throws ApiError on any failure. */
export async function getJson<T>(path: string): Promise<T> {
  let response: Response

  try {
    response = await fetch(`${BASE_URL}${path}`, {
      headers: { Accept: 'application/json' },
    })
  } catch {
    // A network-level failure (server down, wrong port, DNS). Not an HTTP error.
    throw new ApiError('Cannot reach the API. Is the backend running on port 8080?')
  }

  if (!response.ok) {
    throw new ApiError(`The API responded with HTTP ${response.status}`, response.status)
  }

  return (await response.json()) as T
}
