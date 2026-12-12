import { useEffect, useState } from 'react'

const ROUTES = [
  { pattern: /^#\/room\/([A-Za-z0-9]+)$/, name: 'room', param: 'code' },
  { pattern: /^#\/game\/([\w-]+)$/, name: 'game', param: 'gameId' },
  { pattern: /^#\/history$/, name: 'history' },
  { pattern: /^#\/replay\/([\w-]+)$/, name: 'replay', param: 'gameId' },
]

/** Parses "#/game/123" into {name: 'game', gameId: '123'}; anything else is the home page. */
export function parseRoute(hash) {
  const route = ROUTES.find(({ pattern }) => pattern.test(hash))
  if (!route) return { name: 'home' }
  const [, value] = hash.match(route.pattern)
  return route.param ? { name: route.name, [route.param]: value } : { name: route.name }
}

export function navigate(path) {
  window.location.hash = path
}

export function useHashRoute() {
  const [route, setRoute] = useState(() => parseRoute(window.location.hash))
  useEffect(() => {
    const update = () => setRoute(parseRoute(window.location.hash))
    window.addEventListener('hashchange', update)
    return () => window.removeEventListener('hashchange', update)
  }, [])
  return route
}
