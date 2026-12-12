/**
 * Finished games, to list and replay them. Implemented today by LocalHistoryAdapter (games this
 * browser saw finish); later by an adapter of history-service.
 *
 * @typedef {object} HistoryPort
 * @property {(game: import('./GameServicePort.js').Game) => Promise<void>} save
 * @property {() => Promise<import('./GameServicePort.js').Game[]>} list  most recent first
 * @property {(gameId: string) => Promise<import('./GameServicePort.js').Game>} get
 */
export {}
