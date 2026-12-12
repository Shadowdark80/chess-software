/**
 * Who plays in this tab.
 * @param {import('../ports/PlayerIdentityPort.js').PlayerIdentityPort} identity
 */
export function createPlayerUseCases(identity) {
  return {
    current: () => identity.current(),
    enter: (name) => {
      const trimmed = (name ?? '').trim()
      if (trimmed.length < 2) throw new Error('Escribe un nombre de al menos 2 letras.')
      return identity.register(trimmed.slice(0, 24))
    },
    leave: () => identity.forget(),
  }
}
