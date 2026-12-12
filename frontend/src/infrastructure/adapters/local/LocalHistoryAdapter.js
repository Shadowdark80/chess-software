import { serviceError } from '../serviceError.js'
import { createStorageMap } from './storageMap.js'

/**
 * HistoryPort kept in localStorage: the finished games this browser has seen.
 * @returns {import('../../../architecture/ports/HistoryPort.js').HistoryPort}
 */
export function createLocalHistoryAdapter(storage = localStorage) {
  const games = createStorageMap(storage, 'chess.history')
  return {
    save: async (game) => games.set(game.id, game),
    list: async () => games.values().sort((a, b) => b.updatedAt.localeCompare(a.updatedAt)),
    get: async (gameId) => {
      if (!games.has(gameId)) throw serviceError(404, 'Esa partida no está en el historial.')
      return games.get(gameId)
    },
  }
}
