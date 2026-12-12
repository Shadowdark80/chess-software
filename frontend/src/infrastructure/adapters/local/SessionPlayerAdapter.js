const KEY = 'chess.player'

/**
 * PlayerIdentityPort kept in sessionStorage: each browser tab is a different player.
 * @returns {import('../../../architecture/ports/PlayerIdentityPort.js').PlayerIdentityPort}
 */
export function createSessionPlayerAdapter(storage = sessionStorage, newId = () => crypto.randomUUID()) {
  return {
    current: () => JSON.parse(storage.getItem(KEY) ?? 'null'),
    register: (name) => {
      const player = { id: newId(), name }
      storage.setItem(KEY, JSON.stringify(player))
      return player
    },
    forget: () => storage.removeItem(KEY),
  }
}
