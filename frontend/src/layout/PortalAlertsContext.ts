import { createContext, useContext } from 'react'
import type { usePortalAlerts } from './usePortalAlerts'

export const PortalAlertsContext = createContext<ReturnType<typeof usePortalAlerts> | null>(null)
export const usePortalAlertsContext = () => useContext(PortalAlertsContext)
