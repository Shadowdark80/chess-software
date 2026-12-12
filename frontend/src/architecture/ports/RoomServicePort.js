/**
 * Contract with room-service: the mechanism that puts two players in touch through a short code.
 * Implemented today by LocalRoomAdapter (shared by the tabs of one browser); later by an HTTP adapter.
 * When the second player joins, the room service creates the game and stores its id in the room.
 *
 * @typedef {{
 *   code: string, host: import('./GameServicePort.js').Player,
 *   guest: import('./GameServicePort.js').Player | null,
 *   gameId: string | null, createdAt: string
 * }} Room
 *
 * @typedef {object} RoomServicePort
 * @property {(host: import('./GameServicePort.js').Player) => Promise<Room>} create
 * @property {(code: string, guest: import('./GameServicePort.js').Player) => Promise<Room>} join
 * @property {(code: string) => Promise<Room>} find
 * @property {() => Promise<Room[]>} listWaiting  rooms that still wait for a rival
 */
export {}
