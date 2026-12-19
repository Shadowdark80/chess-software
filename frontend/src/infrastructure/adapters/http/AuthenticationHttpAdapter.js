import { createPlayerSession } from '../local/playerSession.js'
import { serviceError } from '../serviceError.js'
import { createHttpClient } from './httpClient.js'

const REGISTER_MESSAGES = { 409: 'Ese nombre ya está en uso. Elige otro o inicia sesión.' }
const LOGIN_MESSAGES = { 401: 'Usuario o contraseña incorrectos.' }

/**
 * PlayerIdentityPort over authentication-service (/api/auth). The tab only remembers the player and
 * the token in its session; the password is never stored.
 * @returns {import('../../../architecture/ports/PlayerIdentityPort.js').PlayerIdentityPort}
 */
export function createAuthenticationHttpAdapter(session = createPlayerSession(), { baseUrl = '/api/auth', fetchFn } = {}) {
  const request = createHttpClient({ baseUrl, serviceName: 'authentication-service', token: session.token, fetchFn })

  const open = (path, messages) => async (username, password) => {
    const { token, player } = await request(path, { username, password }).catch(explainWith(messages))
    return session.save({ id: player.id, name: player.username }, token)
  }

  return {
    current: session.current,
    register: open('/register', REGISTER_MESSAGES),
    login: open('/login', LOGIN_MESSAGES),
    isStillValid: () => request('/me').then(() => true, (error) => error.status !== 401),
    forget: session.forget,
  }
}

const explainWith = (messages) => (error) => {
  throw serviceError(error.status, messages[error.status] ?? error.message)
}
