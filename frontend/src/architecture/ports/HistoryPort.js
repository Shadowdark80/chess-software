/**
 * Finished games, to list and replay them. Implemented by HistoryHttpAdapter (history-service: the
 * games of the connected player, archived by game-service) and, in demo mode, by LocalHistoryAdapter
 * (games this browser saw finish).
 *
 * @typedef {object} HistoryPort
 * @property {(game: import('./GameServicePort.js').Game) => Promise<void>} save
 * @property {() => Promise<import('./GameServicePort.js').Game[]>} list  most recent first
 * @property {(gameId: string) => Promise<import('./GameServicePort.js').Game>} get
 */
export {}
