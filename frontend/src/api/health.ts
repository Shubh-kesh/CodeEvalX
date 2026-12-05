import { getJson } from './client'

/** Mirrors the backend `HealthResponse` record. Keep the two in sync. */
export type ComponentStatus = 'UP' | 'DOWN'

export interface Health {
  api: ComponentStatus
  database: ComponentStatus
  version: string
}

export function fetchHealth(): Promise<Health> {
  return getJson<Health>('/api/health')
}
