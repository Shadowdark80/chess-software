import { createPlayerSession } from './playerSession.js'

/**
 * PlayerIdentityPort without player-service: the id is generated in the browser. Used by the tests
 * and by the demo mode.
 * @returns {import('../../../architecture/ports/PlayerIdentityPort.js').PlayerIdentityPort}
 */
export function createSessionPlayerAdapter(session = createPlayerSession(), newId = () => crypto.randomUUID()) {
  return {
    current: session.current,
    enter: async (username) => session.save({ id: newId(), name: username }),
    forget: session.forget,
  }
}
