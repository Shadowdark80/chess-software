import { serviceError } from '../serviceError.js'

/**
 * GameServicePort over HTTP. Uses relative URLs (/api/games...), so it always goes through nginx
 * in production and through the Vite proxy in development.
 * @returns {import('../../../architecture/ports/GameServicePort.js').GameServicePort}
 */
export function createGameHttpAdapter(baseUrl = '/api/games', fetchFn = (...args) => fetch(...args)) {
  const request = async (path, body) => {
    const response = await send(fetchFn, `${baseUrl}${path}`, body)
    const payload = await response.json().catch(() => ({}))
    if (!response.ok) throw serviceError(response.status, payload.message ?? `Error ${response.status}`)
    return payload
  }

  return {
    create: (whitePlayer, blackPlayer) => request('', { whitePlayer, blackPlayer }),
    get: (gameId) => request(`/${encodeURIComponent(gameId)}`),
    move: (gameId, playerId, from, to) => request(`/${encodeURIComponent(gameId)}/moves`, { playerId, from, to }),
    resign: (gameId, playerId) => request(`/${encodeURIComponent(gameId)}/resign`, { playerId }),
  }
}

async function send(fetchFn, url, body) {
  const options = body === undefined
    ? { method: 'GET' }
    : { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }
  try {
    return await fetchFn(url, options)
  } catch {
    throw serviceError(503, 'No se puede conectar con game-service. ¿Está arrancado?')
  }
}
