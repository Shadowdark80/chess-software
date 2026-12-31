import { useRef, useState } from 'react'
import { useServices } from '../servicesContext.js'
import { useErrorHandler } from '../hooks/useErrorHandler.js'
import { useToast } from '../hooks/toastContext.js'
import { navigate } from '../hooks/useHashRoute.js'
import { useLiveUpdates } from '../hooks/useLiveUpdates.js'

const CLOSED = { tone: 'info', title: 'Sala cerrada', message: 'Esa sala ya no está disponible.' }

/**
 * The host waits here, with the code to share, until the rival joins and the game exists. realtime-service tells
 * the page at once; while that connection is not open, it asks room-service every second.
 */
export default function RoomPage({ route, player, onSessionExpired }) {
  const { rooms } = useServices()
  const toast = useToast()
  const onError = useErrorHandler(onSessionExpired)
  const [room, setRoom] = useState(null)
  const [copied, setCopied] = useState(false)
  const closing = useRef(false)

  const leave = (reason) => {
    toast(reason)
    navigate('/')
  }

  const show = (found) => {
    setRoom(found)
    if (found.gameId) navigate(`/game/${found.gameId}`)
    if (found.status === 'CLOSED' && !closing.current) leave(CLOSED)
  }

  useLiveUpdates(
    (onStatus) => rooms.watch(route.code, { onRoom: show, onStatus }),
    () => rooms.find(route.code).then(show).catch(leave))

  const close = () => {
    closing.current = true
    rooms.close(route.code, player).then(() => navigate('/')).catch((error) => {
      closing.current = false
      onError(error)
    })
  }

  const copy = async () => {
    await navigator.clipboard?.writeText(route.code)
    setCopied(true)
    setTimeout(() => setCopied(false), 1800)
  }

  return (
    <section className="room card card--center">
      <p className="eyebrow">Sala creada</p>
      <h1 className="title">Comparte este código</h1>
      <div className="room__code" aria-label={`Código ${route.code.split('').join(' ')}`}>
        {route.code.split('').map((letter, index) => <span key={index}>{letter}</span>)}
      </div>
      <button type="button" className="button button--secondary" onClick={copy}>{copied ? '¡Copiado!' : 'Copiar código'}</button>
      <div className="room__waiting">
        <span className="pulse" aria-hidden="true" />
        <span>{room?.guest ? `${room.guest.name} se ha unido…` : 'Esperando a que se una tu rival'}</span>
      </div>
      <p className="hint">Tu rival entra en «Unirse con código». Puede hacerlo desde otro ordenador o, para probarlo solo, desde otra pestaña con otra cuenta.</p>
      <div className="game__actions">
        <button type="button" className="button button--ghost-danger" onClick={close} disabled={!room || room.status !== 'WAITING'}>Cerrar sala</button>
        <a className="button button--quiet" href="#/">Volver al inicio</a>
      </div>
    </section>
  )
}
