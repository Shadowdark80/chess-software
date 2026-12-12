import { applyMove, initialBoard, parseBoard, toApiBoard } from '../../../architecture/domain/board.js'
import { opposite } from '../../../architecture/domain/notation.js'
import { serviceError } from '../serviceError.js'

/**
 * In-memory double of game-service: same contract, but it only checks turns and ownership of the
 * piece, not the chess rules. Used by the tests and to run the frontend without the backend.
 * `games` is any Map-like store; pass a storage map to share the games between tabs.
 * @returns {import('../../../architecture/ports/GameServicePort.js').GameServicePort}
 */
export function createMockGameAdapter({ games = new Map(), newId = () => crypto.randomUUID(), now = () => new Date().toISOString() } = {}) {
  const find = (gameId) => {
    if (!games.has(gameId)) throw serviceError(404, `Game ${gameId} does not exist.`)
    return games.get(gameId)
  }
  const store = (game) => {
    games.set(game.id, game)
    return structuredClone(game)
  }

  return {
    create: async (whitePlayer, blackPlayer) =>
      store({ id: newId(), whitePlayer, blackPlayer, status: 'IN_PROGRESS', turn: 'WHITE', board: toApiBoard(initialBoard()), moves: [], createdAt: now(), updatedAt: now() }),
    get: async (gameId) => structuredClone(find(gameId)),
    move: async (gameId, playerId, from, to) => store(play(find(gameId), playerId, from, to, now())),
    resign: async (gameId, playerId) => store(resign(find(gameId), playerId, now())),
  }
}

function play(game, playerId, from, to, now) {
  const color = requireTurn(game, playerId)
  const board = parseBoard(game.board)
  if (board[from]?.color !== color) throw serviceError(422, `Invalid move ${from}-${to}: There is no piece of yours on the origin square.`)
  const moves = [...game.moves, { number: game.moves.length + 1, color, from, to }]
  return { ...game, board: toApiBoard(applyMove(board, { from, to })), moves, turn: opposite(color), updatedAt: now }
}

function resign(game, playerId, now) {
  const color = colorOf(requireInProgress(game), playerId)
  const outcome = color === 'WHITE' ? 'BLACK_WINS' : 'WHITE_WINS'
  return { ...game, status: 'FINISHED', result: { outcome, reason: 'RESIGNATION' }, updatedAt: now }
}

function requireTurn(game, playerId) {
  const color = colorOf(requireInProgress(game), playerId)
  if (color !== game.turn) throw serviceError(409, `It is not your turn: ${game.turn} must move.`)
  return color
}

function requireInProgress(game) {
  if (game.status === 'FINISHED') throw serviceError(409, `Game ${game.id} is already finished.`)
  return game
}

function colorOf(game, playerId) {
  const colors = { [game.whitePlayer.id]: 'WHITE', [game.blackPlayer.id]: 'BLACK' }
  if (!colors[playerId]) throw serviceError(409, `Player ${playerId} does not play in game ${game.id}.`)
  return colors[playerId]
}
