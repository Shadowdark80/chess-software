import { createPlayerSession } from '../local/playerSession.js'
import { createHttpClient } from './httpClient.js'

const USERNAME_TAKEN = 409

/**
 * PlayerIdentityPort over player-service (/api/players). The player and its id belong to the
 * service; the tab only remembers who it is in its session.
 * There are no passwords until authentication-service exists, so entering with a username that is
 * already registered recovers that player.
 * @returns {import('../../../architecture/ports/PlayerIdentityPort.js').PlayerIdentityPort}
 */
export function createPlayerHttpAdapter(session = createPlayerSession(), baseUrl = '/api/players', fetchFn) {
  const request = createHttpClient(baseUrl, 'player-service', fetchFn)
  const recover = (username) => request(`?username=${encodeURIComponent(username)}`)

  const registerOrRecover = (username) =>
    request('', { username }).catch((error) => {
      if (error.status !== USERNAME_TAKEN) throw error
      return recover(username)
    })

  return {
    current: session.current,
    enter: async (username) => session.save(toPlayer(await registerOrRecover(username))),
    forget: session.forget,
  }
}

const toPlayer = ({ id, username }) => ({ id, name: username })
