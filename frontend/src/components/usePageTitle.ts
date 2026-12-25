import { useEffect } from 'react'

/** Sets the browser tab title for the page (helps screen-reader users and browser history). */
export function usePageTitle(title: string): void {
  useEffect(() => {
    document.title = `${title} · CivicConnect`
  }, [title])
}
