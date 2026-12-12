import { boardAfter } from '../domain/board.js'

/**
 * Finished games and their move-by-move replay.
 * @param {import('../ports/HistoryPort.js').HistoryPort} history
 */
export function createHistoryUseCases(history) {
  return {
    list: () => history.list(),
    get: (gameId) => history.get(gameId),
    /** Board and last move after `step` moves (0 = initial position). */
    replay: (game, step) => {
      const clamped = Math.min(Math.max(step, 0), game.moves.length)
      return { step: clamped, board: boardAfter(game.moves, clamped), lastMove: game.moves[clamped - 1] ?? null }
    },
  }
}
