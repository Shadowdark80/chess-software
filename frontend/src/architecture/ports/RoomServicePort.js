/**
 * Contract with room-service: the mechanism that puts two players in touch through a short code.
 * Implemented by RoomHttpAdapter (room-service) and LocalRoomAdapter (the tabs of one browser, for
 * the tests and the demo mode). When the guest joins, the game is created and its id stored in the room.
 *
 * @typedef {{
 *   code: string, host: import('./GameServicePort.js').Player,
 *   guest: import('./GameServicePort.js').Player | null,
 *   status: 'WAITING' | 'PLAYING' | 'CLOSED', gameId: string | null, createdAt: string
 * }} Room
 *
 * @typedef {object} RoomServicePort
 * @property {(host: import('./GameServicePort.js').Player) => Promise<Room>} create
 * @property {(code: string, guest: import('./GameServicePort.js').Player) => Promise<Room>} join
 * @property {(code: string, host: import('./GameServicePort.js').Player) => Promise<Room>} close  only the host, while it waits
 * @property {(code: string) => Promise<Room>} find
 * @property {() => Promise<Room[]>} listWaiting  rooms that still wait for a rival
 */
export {}
