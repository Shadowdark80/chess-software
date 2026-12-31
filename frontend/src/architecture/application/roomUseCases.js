/**
 * Putting two players in touch with a room code.
 * @param {import('../ports/RoomServicePort.js').RoomServicePort} rooms
 * @param {import('../ports/LiveUpdatesPort.js').LiveUpdatesPort} live
 */
export function createRoomUseCases(rooms, live) {
  return {
    create: (host) => rooms.create(host),
    join: (code, guest) => {
      if (!code?.trim()) return Promise.reject(new Error('Escribe el código de la sala.'))
      return rooms.join(code, guest)
    },
    close: (code, host) => rooms.close(code, host),
    find: (code) => rooms.find(code),
    listWaiting: () => rooms.listWaiting(),
    watch: (code, { onRoom, onStatus }) => live.watch('rooms', code, { onStatus, onData: onRoom }),
  }
}
