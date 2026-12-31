/**
 * Contract with realtime-service. Implemented by WebSocketLiveAdapter (real) and NoLiveUpdatesAdapter (demo mode,
 * where there is no realtime-service and the pages keep asking every second).
 *
 * `watch` subscribes to one game ('games') or one room ('rooms') and returns a function that stops watching.
 * `onData` receives the game or the room exactly as game-service or room-service return it.
 * `onStatus(true)` means the live connection is open; `onStatus(false)` means it is not (yet, or any more), so the
 * caller must ask the service itself. After every reconnection the caller should also ask for the current state,
 * because the notices sent while it was disconnected are lost.
 *
 * @typedef {'games'|'rooms'} Channel
 * @typedef {{onData: (data: object) => void, onStatus: (connected: boolean) => void}} LiveHandlers
 *
 * @typedef {object} LiveUpdatesPort
 * @property {(channel: Channel, id: string, handlers: LiveHandlers) => () => void} watch
 */
export {}
