import { createHttpClient } from './httpClient.js'

/**
 * GameServicePort over HTTP. Uses relative URLs (/api/games...), so it always goes through nginx
 * in production and through the Vite proxy in development. game-service takes the player from the
 * token, so the playerId of the port is not sent.
 * @returns {import('../../../architecture/ports/GameServicePort.js').GameServicePort}
 */
export function createGameHttpAdapter({ token, baseUrl = '/api/games', fetchFn } = {}) {
  const request = createHttpClient({ baseUrl, serviceName: 'game-service', token, fetchFn })

  return {
    create: (whitePlayer, blackPlayer) => request('', { whitePlayer, blackPlayer }),
    get: (gameId) => request(`/${encodeURIComponent(gameId)}`),
    move: (gameId, _playerId, from, to) => request(`/${encodeURIComponent(gameId)}/moves`, { from, to }),
    resign: (gameId) => request(`/${encodeURIComponent(gameId)}/resign`, {}),
  }
}
