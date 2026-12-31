// Plays the browser that watches a game: it subscribes through nginx and waits for the first move.
// Usage: node expect-live-move.mjs <base ws url> <game id>. Prints "open" when connected.
const [baseUrl, gameId] = process.argv.slice(2)
const socket = new WebSocket(`${baseUrl}/ws/games/${gameId}`)
setTimeout(() => {
  console.error('No notice after 10 s')
  process.exit(1)
}, 10000)
socket.onopen = () => console.log('open')
socket.onmessage = (event) => {
  const notice = JSON.parse(event.data)
  if (notice.data.moves.length === 1) {
    console.log(notice.event, notice.data.moves[0].to)
    process.exit(0)
  }
}
