import { serviceError } from '../serviceError.js'

// What nginx or the Vite proxy answer when the microservice behind them is down.
const GATEWAY_ERRORS = [502, 503, 504]

/**
 * Small JSON client shared by the HTTP adapters. `request(path)` sends a GET and
 * `request(path, body)` a POST; both reject with an Error carrying the HTTP `status`
 * (503 when the service cannot be reached).
 */
export function createHttpClient(baseUrl, serviceName, fetchFn = (...args) => fetch(...args)) {
  const unavailable = () => serviceError(503, `No se puede conectar con ${serviceName}. ¿Está arrancado?`)

  return async (path, body) => {
    const response = await fetchFn(`${baseUrl}${path}`, optionsFor(body)).catch(() => { throw unavailable() })
    if (GATEWAY_ERRORS.includes(response.status)) throw unavailable()
    const payload = await response.json().catch(() => ({}))
    if (!response.ok) throw serviceError(response.status, payload.message ?? `Error ${response.status}`)
    return payload
  }
}

function optionsFor(body) {
  return body === undefined
    ? { method: 'GET' }
    : { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }
}
