import { useEffect, useState } from 'react'

const KEY = 'chess.theme'

function initialTheme() {
  const saved = localStorage.getItem(KEY)
  if (saved) return saved
  return window.matchMedia?.('(prefers-color-scheme: light)').matches ? 'light' : 'dark'
}

/** Dark by default, light if the system prefers it, and the user's choice is remembered. */
export function useTheme() {
  const [theme, setTheme] = useState(initialTheme)
  useEffect(() => {
    document.documentElement.dataset.theme = theme
    localStorage.setItem(KEY, theme)
  }, [theme])
  return [theme, () => setTheme((current) => (current === 'dark' ? 'light' : 'dark'))]
}
