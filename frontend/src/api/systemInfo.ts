export interface SystemInfo {
  name: string
  version: string
  profiles: string[]
  notice: string
  serverTime: string
}

/** Calls the public system-info endpoint to confirm the backend is reachable. */
export async function fetchSystemInfo(signal?: AbortSignal): Promise<SystemInfo> {
  const response = await fetch('/api/v1/system/info', { signal, headers: { Accept: 'application/json' } })
  if (!response.ok) {
    throw new Error(`Backend responded with HTTP ${response.status}`)
  }
  return (await response.json()) as SystemInfo
}
