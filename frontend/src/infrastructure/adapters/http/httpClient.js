import { serviceError } from '../serviceError.js'

// What nginx or the Vite proxy answer when the microservice behind them is down. A microservice can
// also answer 502 itself (room-service, when game-service fails), but then with a JSON message.
const GATEWAY_ERRORS = [502, 503, 504]
const SESSION_EXPIRED = 'Tu sesión ha caducado. Vuelve a iniciar sesión.'

/**
 * Small JSON client shared by the HTTP adapters. `request(path)` sends a GET and
 * `request(path, body)` a POST, with the player's token if there is one; both reject with an
 * Error carrying the HTTP `status` (503 when the service cannot be reached).
 */
export function createHttpClient({ baseUrl, serviceName, token = () => null, fetchFn = (...args) => fetch(...args) }) {
  const unavailable = () => serviceError(503, `No se puede conectar con ${serviceName}. ¿Está arrancado?`)

  return async (path, body) => {
    const response = await fetchFn(`${baseUrl}${path}`, optionsFor(body, token())).catch(() => { throw unavailable() })
    const payload = await response.json().catch(() => ({}))
    if (GATEWAY_ERRORS.includes(response.status) && !payload.message) throw unavailable()
    if (!response.ok) throw serviceError(response.status, messageOf(response.status, payload))
    return payload
  }
}

function messageOf(status, payload) {
  return status === 401 ? SESSION_EXPIRED : payload.message ?? `Error ${status}`
}

function optionsFor(body, token) {
  const authorization = token ? { Authorization: `Bearer ${token}` } : {}
  return body === undefined
    ? { method: 'GET', headers: authorization }
    : { method: 'POST', headers: { 'Content-Type': 'application/json', ...authorization }, body: JSON.stringify(body) }
}
