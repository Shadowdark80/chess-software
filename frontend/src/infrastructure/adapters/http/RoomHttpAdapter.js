import { serviceError } from '../serviceError.js'
import { createHttpClient } from './httpClient.js'

const MESSAGES = {
  400: 'Ese código no es válido: son 5 letras o números.',
  403: 'Solo quien creó la sala puede cerrarla.',
  404: 'No existe ninguna sala con ese código.',
  502: 'No se ha podido empezar la partida: el servicio de partidas no responde. Inténtalo de nuevo.',
}

/** room-service answers 409 for three different reasons. */
const CONFLICTS = [
  [/already have room (\w+)/, (code) => `Ya tienes la sala ${code} esperando rival.`],
  [/own room/, () => 'Esta sala es tuya: comparte el código con tu rival.'],
  [/./, () => 'Esa sala ya no está esperando rival.'],
]

/**
 * RoomServicePort over room-service (/api/rooms), so rooms work between different computers.
 * room-service takes the player from the token, so the host and guest of the port are not sent;
 * when the guest joins, room-service itself creates the game in game-service.
 * @returns {import('../../../architecture/ports/RoomServicePort.js').RoomServicePort}
 */
export function createRoomHttpAdapter({ token, baseUrl = '/api/rooms', fetchFn } = {}) {
  const request = createHttpClient({ baseUrl, serviceName: 'room-service', token, fetchFn })
  const send = (path, body) => request(path, body).catch(explain)
  const room = (code) => `/${encodeURIComponent(code.trim().toUpperCase())}`

  return {
    create: () => send('', {}),
    join: (code) => send(`${room(code)}/join`, {}),
    close: (code) => send(`${room(code)}/close`, {}),
    find: (code) => send(room(code)),
    listWaiting: () => send(''),
  }
}

function explain(error) {
  throw serviceError(error.status, error.status === 409 ? conflict(error.message) : MESSAGES[error.status] ?? error.message)
}

function conflict(message = '') {
  const [pattern, explanation] = CONFLICTS.find(([candidate]) => candidate.test(message))
  return explanation(message.match(pattern)[1])
}
