/**
 * Contract with game-service. Implemented by GameHttpAdapter (real) and MockGameAdapter (in memory).
 * Every method returns a promise of a Game exactly as game-service sends it, and rejects with an
 * Error carrying `status` (400, 404, 409, 422...) and the backend message.
 *
 * @typedef {{id: string, name: string}} Player
 * @typedef {{number: number, color: 'WHITE'|'BLACK', from: string, to: string}} MoveEntry
 * @typedef {{outcome: 'WHITE_WINS'|'BLACK_WINS'|'DRAW', reason: 'CHECKMATE'|'STALEMATE'|'RESIGNATION'}} GameResult
 * @typedef {{
 *   id: string, whitePlayer: Player, blackPlayer: Player,
 *   status: 'IN_PROGRESS'|'FINISHED', turn: 'WHITE'|'BLACK', result?: GameResult,
 *   board: Object<string, string>, moves: MoveEntry[], createdAt: string, updatedAt: string
 * }} Game
 *
 * @typedef {object} GameServicePort
 * @property {(whitePlayer: Player, blackPlayer: Player) => Promise<Game>} create
 * @property {(gameId: string) => Promise<Game>} get
 * @property {(gameId: string, playerId: string, from: string, to: string) => Promise<Game>} move
 * @property {(gameId: string, playerId: string) => Promise<Game>} resign
 */
export {}
