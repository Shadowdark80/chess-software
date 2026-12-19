import { isValidPassword, PASSWORD_HINT } from '../domain/password.js'
import { isValidUsername, USERNAME_HINT } from '../domain/username.js'

/**
 * Who plays in this tab.
 * @param {import('../ports/PlayerIdentityPort.js').PlayerIdentityPort} identity
 */
export function createPlayerUseCases(identity) {
  return {
    current: () => identity.current(),
    register: async (name, password) => identity.register(validUsername(name), validPassword(password)),
    login: async (name, password) => identity.login(validUsername(name), validPassword(password)),
    isStillValid: () => identity.isStillValid(),
    leave: () => identity.forget(),
  }
}

function validUsername(name) {
  const username = (name ?? '').trim()
  if (!isValidUsername(username)) throw new Error(USERNAME_HINT)
  return username
}

function validPassword(password) {
  if (!isValidPassword(password ?? '')) throw new Error(PASSWORD_HINT)
  return password
}
