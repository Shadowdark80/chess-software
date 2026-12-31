import { useEffect, useRef, useState } from 'react'
import { usePolling } from './usePolling.js'

/**
 * Keeps a page up to date. While `active`, it subscribes with `subscribe(onStatus)` (which returns the function
 * that stops it). Each time the live connection opens it calls `refresh` once, to catch up with what happened
 * while it was not connected; while it is not connected it calls `refresh` every second, as before.
 * Returns true while the page is receiving live updates.
 */
export function useLiveUpdates(subscribe, refresh, active = true) {
  const [connected, setConnected] = useState(false)
  const latest = useRef({ subscribe, refresh })
  useEffect(() => {
    latest.current = { subscribe, refresh }
  })
  useEffect(() => {
    if (!active) return undefined
    const stop = latest.current.subscribe((isConnected) => {
      setConnected(isConnected)
      if (isConnected) latest.current.refresh()
    })
    return () => {
      stop()
      setConnected(false)
    }
  }, [active])
  usePolling(() => latest.current.refresh(), 1000, active && !connected)
  return active && connected
}
