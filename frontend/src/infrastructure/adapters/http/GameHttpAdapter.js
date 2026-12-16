import { createHttpClient } from './httpClient.js'

/**
 * GameServicePort over HTTP. Uses relative URLs (/api/games...), so it always goes through nginx
 * in production and through the Vite proxy in development.
 * @returns {import('../../../architecture/ports/GameServicePort.js').GameServicePort}
 */
export function createGameHttpAdapter(baseUrl = '/api/games', fetchFn) {
  const request = createHttpClient(baseUrl, 'game-service', fetchFn)

  return {
    create: (whitePlayer, blackPlayer) => request('', { whitePlayer, blackPlayer }),
    get: (gameId) => request(`/${encodeURIComponent(gameId)}`),
    move: (gameId, playerId, from, to) => request(`/${encodeURIComponent(gameId)}/moves`, { playerId, from, to }),
    resign: (gameId, playerId) => request(`/${encodeURIComponent(gameId)}/resign`, { playerId }),
  }
}
