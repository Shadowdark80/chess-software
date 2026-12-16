/**
 * Who is using this tab. Implemented today by SessionPlayerAdapter (sessionStorage, so every tab is
 * a different player); later by an adapter of player-service.
 *
 * @typedef {object} PlayerIdentityPort
 * @property {() => import('./GameServicePort.js').Player | null} current
 * @property {(name: string) => import('./GameServicePort.js').Player} register
 * @property {() => void} forget
 */
export {}
