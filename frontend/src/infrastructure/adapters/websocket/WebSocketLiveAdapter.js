const RETRY_DELAYS_MS = [500, 1000, 2000, 4000, 8000]

const defaultBaseUrl = () => `${globalThis.location?.protocol === 'https:' ? 'wss' : 'ws'}://${globalThis.location?.host}/ws`

const parse = (text) => {
  try {
    return JSON.parse(text)
  } catch {
    return null
  }
}

/**
 * LiveUpdatesPort over WebSocket (/ws/{channel}/{id}, through nginx). When the connection drops it reconnects by
 * itself, waiting a little longer each time (0.5, 1, 2, 4 and then every 8 s). If the browser has no WebSocket it
 * reports that it is not connected, so the page falls back to asking every second.
 * @returns {import('../../../architecture/ports/LiveUpdatesPort.js').LiveUpdatesPort}
 */
export function createWebSocketLiveAdapter({
  baseUrl = defaultBaseUrl(), WebSocketImpl = globalThis.WebSocket, retryDelaysMs = RETRY_DELAYS_MS,
  setTimer = setTimeout, clearTimer = clearTimeout,
} = {}) {
  return {
    watch: (channel, id, { onData, onStatus }) => {
      if (!WebSocketImpl) {
        onStatus(false)
        return () => {}
      }
      let socket = null
      let timer = null
      let failures = 0

      const connect = () => {
        socket = new WebSocketImpl(`${baseUrl}/${channel}/${encodeURIComponent(id)}`)
        socket.onopen = () => {
          failures = 0
          onStatus(true)
        }
        socket.onmessage = (event) => {
          const notice = parse(event.data)
          if (notice?.channel === channel && notice.id === id) onData(notice.data)
        }
        socket.onclose = () => {
          onStatus(false)
          timer = setTimer(connect, retryDelaysMs[Math.min(failures++, retryDelaysMs.length - 1)])
        }
      }

      connect()
      return () => {
        clearTimer(timer)
        socket.onclose = null
        socket.close()
      }
    },
  }
}
