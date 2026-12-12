import { serviceError } from '../serviceError.js'
import { createStorageMap } from './storageMap.js'

const ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'

/**
 * RoomServicePort kept in localStorage, so the tabs of one browser share the rooms. It plays the
 * role room-service will have: when the guest joins, it asks game-service to create the game
 * (host plays white) and stores the game id in the room.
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
      const room = { code: newCode(random, rooms), host, guest: null, gameId: null, createdAt: now() }
      rooms.set(room.code, room)
      return room
    },
    join: async (code, guest) => {
      const room = requireJoinable(await find(code), guest)
      const game = await games.create(room.host, guest)
      const joined = { ...room, guest, gameId: game.id }
      rooms.set(joined.code, joined)
      return joined
    },
    find,
    listWaiting: async () =>
      rooms.values().filter((room) => !room.guest).sort((a, b) => b.createdAt.localeCompare(a.createdAt)),
  }
}

function requireJoinable(room, guest) {
  if (room.host.id === guest.id) throw serviceError(409, 'Esta sala es tuya: comparte el código con tu rival.')
  if (room.guest) throw serviceError(409, `La sala ${room.code} ya está completa.`)
  return room
}

function normalize(code = '') {
  return code.trim().toUpperCase()
}

function newCode(random, rooms) {
  const code = Array.from({ length: 5 }, () => ALPHABET[Math.floor(random() * ALPHABET.length)]).join('')
  return rooms.has(code) ? newCode(random, rooms) : code
}
