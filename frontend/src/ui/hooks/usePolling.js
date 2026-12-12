import { useEffect, useRef } from 'react'

/** Calls `task` now and then every `intervalMs` while `active` is true. */
export function usePolling(task, intervalMs, active = true) {
  const latest = useRef(task)
  useEffect(() => {
    latest.current = task
  })
  useEffect(() => {
    if (!active) return undefined
    latest.current()
    const timer = setInterval(() => latest.current(), intervalMs)
    return () => clearInterval(timer)
  }, [intervalMs, active])
}
