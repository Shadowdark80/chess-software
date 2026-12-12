import { useState } from 'react'
import { useServices } from '../servicesContext.js'
import { useToast } from '../hooks/toastContext.js'
import { navigate } from '../hooks/useHashRoute.js'
import { usePolling } from '../hooks/usePolling.js'

/** The host waits here, with the code to share, until the rival joins and the game exists. */
export default function RoomPage({ route }) {
  const { rooms } = useServices()
  const toast = useToast()
  const [room, setRoom] = useState(null)
  const [copied, setCopied] = useState(false)

  usePolling(async () => {
    try {
      const found = await rooms.find(route.code)
      setRoom(found)
      if (found.gameId) navigate(`/game/${found.gameId}`)
    } catch (error) {
      toast(error)
      navigate('/')
    }
  }, 1000)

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
      <p className="hint">Tu rival entra en «Unirse con código». Para probarlo solo, abre otra pestaña de este navegador.</p>
      <a className="button button--quiet" href="#/">Volver al inicio</a>
    </section>
  )
}
