import { newestGame } from '../domain/progress.js'

/**
 * Playing a game. Finished games are archived in the history automatically.
 * @param {import('../ports/GameServicePort.js').GameServicePort} games
 * @param {import('../ports/HistoryPort.js').HistoryPort} history
 * @param {import('../ports/LiveUpdatesPort.js').LiveUpdatesPort} live
 */
export function createGameUseCases(games, history, live) {
  const archiveIfFinished = async (game) => {
    if (game.status === 'FINISHED') await history.save(game)
    return game
  }

  return {
    load: (gameId) => games.get(gameId).then(archiveIfFinished),
    move: (gameId, player, from, to) => games.move(gameId, player.id, from, to).then(archiveIfFinished),
    resign: (gameId, player) => games.resign(gameId, player.id).then(archiveIfFinished),
    watch: (gameId, { onGame, onStatus }) =>
      live.watch('games', gameId, { onStatus, onData: (game) => archiveIfFinished(game).then(onGame) }),
    newest: newestGame,
    colorOf: (game, player) => ({ [game.whitePlayer.id]: 'WHITE', [game.blackPlayer.id]: 'BLACK' })[player?.id] ?? null,
    isMyTurn: (game, color) => game.status === 'IN_PROGRESS' && game.turn === color,
  }
}
