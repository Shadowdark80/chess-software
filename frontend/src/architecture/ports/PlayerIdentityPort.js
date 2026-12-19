/**
 * Who is using this tab. Implemented by AuthenticationHttpAdapter (authentication-service) and
 * SessionPlayerAdapter (only in the browser, for the tests and the demo mode).
 *
 * @typedef {object} PlayerIdentityPort
 * @property {() => import('./GameServicePort.js').Player | null} current  player remembered by the tab
 * @property {(username: string, password: string) => Promise<import('./GameServicePort.js').Player>} register
 * @property {(username: string, password: string) => Promise<import('./GameServicePort.js').Player>} login
 * @property {() => Promise<boolean>} isStillValid  whether the remembered session is still accepted
 * @property {() => void} forget
 */
export {}
