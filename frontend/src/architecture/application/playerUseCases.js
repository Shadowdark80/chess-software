import { isValidUsername, USERNAME_HINT } from '../domain/username.js'

/**
 * Who plays in this tab.
 * @param {import('../ports/PlayerIdentityPort.js').PlayerIdentityPort} identity
 */
export function createPlayerUseCases(identity) {
  return {
    current: () => identity.current(),
    enter: async (name) => {
      const username = (name ?? '').trim()
      if (!isValidUsername(username)) throw new Error(USERNAME_HINT)
      return identity.enter(username)
    },
    leave: () => identity.forget(),
  }
}
