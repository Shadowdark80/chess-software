/**
 * Who is using this tab. Implemented by PlayerHttpAdapter (player-service) and
 * SessionPlayerAdapter (only in the browser, for the tests and the demo mode).
 *
 * @typedef {object} PlayerIdentityPort
 * @property {() => import('./GameServicePort.js').Player | null} current  player remembered by the tab
 * @property {(username: string) => Promise<import('./GameServicePort.js').Player>} enter
 *   registers the username, or recovers its player if it is already registered
 * @property {() => void} forget
 */
export {}
