import { serviceError } from '../serviceError.js'
import { createStorageMap } from './storageMap.js'

const ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'

/**
 * RoomServicePort kept in localStorage, so the tabs of one browser share the rooms. Used by the
 * tests and the demo mode; it does what room-service does: when the guest joins, it asks the game
 * service to create the game (host plays white) and stores the game id in the room.
 * @param {import('../../../architecture/ports/GameServicePort.js').GameServicePort} games
 * @returns {import('../../../architecture/ports/RoomServicePort.js').RoomServicePort}
 */
export function createLocalRoomAdapter(games, storage = localStorage, { now = () => new Date().toISOString(), random = Math.random } = {}) {
  const rooms = createStorageMap(storage, 'chess.rooms')

  const find = async (code) => {
    const room = rooms.get(normalize(code))
    if (!room) throw serviceError(404, `No existe ninguna sala con el código ${normalize(code)}.`)
    return room
  }

  return {
    create: async (host) => {
      const room = { code: newCode(random, rooms), host, guest: null, status: 'WAITING', gameId: null, createdAt: now() }
      rooms.set(room.code, room)
      return room
    },
    join: async (code, guest) => {
      const room = requireJoinable(await find(code), guest)
      const game = await games.create(room.host, guest)
      const joined = { ...room, guest, status: 'PLAYING', gameId: game.id }
      rooms.set(joined.code, joined)
      return joined
    },
    close: async (code, host) => {
      const room = requireOwnWaitingRoom(await find(code), host)
      const closed = { ...room, status: 'CLOSED' }
      rooms.set(closed.code, closed)
      return closed
    },
    find,
    listWaiting: async () =>
      rooms.values().filter((room) => room.status === 'WAITING').sort((a, b) => b.createdAt.localeCompare(a.createdAt)),
  }
}

function requireJoinable(room, guest) {
  if (room.host.id === guest.id) throw serviceError(409, 'Esta sala es tuya: comparte el código con tu rival.')
  if (room.status !== 'WAITING') throw serviceError(409, `La sala ${room.code} ya no está esperando rival.`)
  return room
}

function requireOwnWaitingRoom(room, host) {
  if (room.host.id !== host.id) throw serviceError(403, 'Solo quien creó la sala puede cerrarla.')
  if (room.status !== 'WAITING') throw serviceError(409, `La sala ${room.code} ya no está esperando rival.`)
  return room
}

function normalize(code = '') {
  return code.trim().toUpperCase()
}

function newCode(random, rooms) {
  const code = Array.from({ length: 5 }, () => ALPHABET[Math.floor(random() * ALPHABET.length)]).join('')
  return rooms.has(code) ? newCode(random, rooms) : code
}
