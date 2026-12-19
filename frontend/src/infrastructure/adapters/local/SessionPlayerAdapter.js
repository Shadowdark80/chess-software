import { createPlayerSession } from './playerSession.js'

/**
 * PlayerIdentityPort without authentication-service: any password is accepted and the id is
 * generated in the browser. Used by the tests and by the demo mode.
 * @returns {import('../../../architecture/ports/PlayerIdentityPort.js').PlayerIdentityPort}
 */
export function createSessionPlayerAdapter(session = createPlayerSession(), newId = () => crypto.randomUUID()) {
  const enter = async (username) => session.save({ id: newId(), name: username }, null)
  return {
    current: session.current,
    register: enter,
    login: enter,
    isStillValid: async () => true,
    forget: session.forget,
  }
}
