import { serviceError } from '../serviceError.js'
import { createHttpClient } from './httpClient.js'

const NOT_YET = 'Esa partida aún no está en el historial. Si acaba de terminar, espera unos segundos y vuelve a intentarlo.'
const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

/**
 * HistoryPort over history-service (/api/history/games): the finished games of the connected player,
 * the same in every browser. game-service archives each game itself when it ends, so `save` does
 * nothing here. That happens a moment after the last move, so `get` asks again a few times
 * before saying that the game is not there.
 * @returns {import('../../../architecture/ports/HistoryPort.js').HistoryPort}
 */
export function createHistoryHttpAdapter({ playerId = () => null, baseUrl = '/api/history/games', fetchFn, retries = 4, retryDelayMs = 750 } = {}) {
  const request = createHttpClient({ baseUrl, serviceName: 'history-service', fetchFn })

  const get = async (gameId, attemptsLeft = retries) => {
    try {
      return toGame(await request(`/${encodeURIComponent(gameId)}`))
    } catch (error) {
      if (error.status !== 404) throw error
      if (attemptsLeft === 0) throw serviceError(404, NOT_YET)
      await wait(retryDelayMs)
      return get(gameId, attemptsLeft - 1)
    }
  }

  return {
    save: async () => {},
    list: async () => (await request(playerId() ? `?playerId=${encodeURIComponent(playerId())}` : '')).map(toGame),
    get: (gameId) => get(gameId),
  }
}

/** history-service calls the dates startedAt and finishedAt; the rest of the frontend uses the names of game-service. */
function toGame(archived) {
  return { ...archived, status: 'FINISHED', createdAt: archived.startedAt, updatedAt: archived.finishedAt }
}
