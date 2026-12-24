import { useState } from 'react'
import { useServices } from '../servicesContext.js'
import { useErrorHandler } from '../hooks/useErrorHandler.js'
import { navigate } from '../hooks/useHashRoute.js'
import { usePolling } from '../hooks/usePolling.js'

/** Create a room, join one with a code, or pick one of the rooms waiting for a rival. */
export default function HomePage({ player, onSessionExpired }) {
  const { rooms } = useServices()
  const onError = useErrorHandler(onSessionExpired)
  const [code, setCode] = useState('')
  const [waiting, setWaiting] = useState([])
  const [busy, setBusy] = useState(false)

  usePolling(() => rooms.listWaiting().then(setWaiting).catch(() => {}), 2000)

  const run = async (action) => {
    setBusy(true)
    try {
      await action()
    } catch (error) {
      onError(error)
    } finally {
      setBusy(false)
    }
  }
  const ownRoom = waiting.find((room) => room.host.id === player.id)
  // A player only has one room waiting at a time: the button takes them back to it.
  const create = () => run(async () => navigate(`/room/${(ownRoom ?? await rooms.create(player)).code}`))
  const join = (roomCode) => run(async () => navigate(`/game/${(await rooms.join(roomCode, player)).gameId}`))

  return (
    <section className="home">
      <header className="page-header">
        <p className="eyebrow">Hola, {player.name}</p>
        <h1 className="title">¿Jugamos una partida?</h1>
      </header>

      <div className="home__grid">
        <article className="card card--feature">
          <span className="card__icon" aria-hidden="true">＋</span>
          <h2>Crear sala</h2>
          <p className="muted">Te damos un código de 5 letras. Compártelo con tu rival y jugarás con blancas.</p>
          <button type="button" className="button button--primary button--wide" onClick={create} disabled={busy}>{ownRoom ? `Volver a tu sala ${ownRoom.code}` : 'Crear sala nueva'}</button>
        </article>

        <article className="card card--feature">
          <span className="card__icon" aria-hidden="true">⇢</span>
          <h2>Unirse con código</h2>
          <p className="muted">Escribe el código que te han pasado. Jugarás con negras.</p>
          <form className="input-row" onSubmit={(event) => { event.preventDefault(); join(code) }}>
            <label htmlFor="room-code" className="sr-only">Código de sala</label>
            <input id="room-code" className="input input--code" value={code} onChange={(event) => setCode(event.target.value.toUpperCase())}
              placeholder="ABC23" maxLength={5} autoComplete="off" />
            <button type="submit" className="button button--secondary" disabled={busy}>Unirse</button>
          </form>
        </article>
      </div>

      <section className="card">
        <div className="section-title">
          <h2>Salas esperando rival</h2>
          <span className="muted">{waiting.length} abiertas</span>
        </div>
        <WaitingRooms rooms={waiting} player={player} onJoin={join} busy={busy} />
      </section>
    </section>
  )
}

function WaitingRooms({ rooms, player, onJoin, busy }) {
  if (rooms.length === 0) return <p className="muted empty">No hay salas abiertas ahora mismo. ¡Crea la primera!</p>
  return (
    <ul className="room-list">
      {rooms.map((room) => (
        <li key={room.code} className="room-list__item">
          <span className="room-list__code">{room.code}</span>
          <span className="room-list__host">{room.host.name}</span>
          {room.host.id === player.id
            ? <a className="button button--quiet" href={`#/room/${room.code}`}>Es tu sala</a>
            : <button type="button" className="button button--secondary" onClick={() => onJoin(room.code)} disabled={busy}>Unirse</button>}
        </li>
      ))}
    </ul>
  )
}
