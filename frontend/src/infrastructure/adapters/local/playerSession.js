const KEY = 'chess.session'

/**
 * The player of this tab and their token, kept in sessionStorage: each browser tab can be a
 * different player. The token is only read by the HTTP adapters, never by the UI.
 */
export function createPlayerSession(storage = sessionStorage) {
  const read = () => JSON.parse(storage.getItem(KEY) ?? '{}')
  return {
    current: () => read().player ?? null,
    token: () => read().token ?? null,
    save: (player, token) => {
      storage.setItem(KEY, JSON.stringify({ player, token }))
      return player
    },
    forget: () => storage.removeItem(KEY),
  }
}
