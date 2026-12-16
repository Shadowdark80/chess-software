const KEY = 'chess.player'

/** The player of this tab, kept in sessionStorage: each browser tab is a different player. */
export function createPlayerSession(storage = sessionStorage) {
  return {
    current: () => JSON.parse(storage.getItem(KEY) ?? 'null'),
    save: (player) => {
      storage.setItem(KEY, JSON.stringify(player))
      return player
    },
    forget: () => storage.removeItem(KEY),
  }
}
