/**
 * LiveUpdatesPort for the demo mode, where there is no realtime-service: it never connects, so the pages keep
 * asking every second, as they did before realtime-service existed.
 * @returns {import('../../../architecture/ports/LiveUpdatesPort.js').LiveUpdatesPort}
 */
export function createNoLiveUpdatesAdapter() {
  return {
    watch: (channel, id, { onStatus }) => {
      onStatus(false)
      return () => {}
    },
  }
}
