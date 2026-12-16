import { useState } from 'react'
import { useServices } from '../servicesContext.js'
import { useToast } from '../hooks/toastContext.js'
import { glyphOf } from '../../architecture/domain/notation.js'
import { USERNAME_HINT } from '../../architecture/domain/username.js'

const SHOWCASE = ['KING', 'QUEEN', 'ROOK', 'BISHOP', 'KNIGHT', 'PAWN']

/** First screen of a tab: the player chooses a name. */
export default function WelcomePage({ onEnter }) {
  const { players } = useServices()
  const toast = useToast()
  const [name, setName] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async (event) => {
    event.preventDefault()
    setBusy(true)
    try {
      onEnter(await players.enter(name))
    } catch (error) {
      toast(error.status ? error : { tone: 'error', title: 'Nombre no válido', message: error.message })
      setBusy(false)
    }
  }

  return (
    <section className="welcome">
      <div className="welcome__copy">
        <p className="eyebrow">Ajedrez en línea entre dos jugadores</p>
        <h1 className="display">Crea una sala, comparte el código y <span className="accent">juega</span>.</h1>
        <p className="lead">Partidas por turnos validadas por el servidor, historial de partidas y repetición movimiento a movimiento.</p>
        <form className="welcome__form card" onSubmit={submit}>
          <label htmlFor="player-name" className="label">¿Cómo te llamas?</label>
          <div className="input-row">
            <input id="player-name" className="input" value={name} onChange={(event) => setName(event.target.value)}
              placeholder="Tu nombre" maxLength={20} autoComplete="nickname" aria-describedby="player-name-hint" autoFocus />
            <button type="submit" className="button button--primary" disabled={busy}>{busy ? 'Entrando…' : 'Entrar'}</button>
          </div>
          <p id="player-name-hint" className="hint">{USERNAME_HINT} Si ya lo has usado antes, recuperas tu jugador.</p>
          <p className="hint">Cada pestaña del navegador es un jugador distinto: abre otra y entra con otro nombre para jugar contra ti mismo.</p>
        </form>
      </div>
      <div className="welcome__art" aria-hidden="true">
        {SHOWCASE.map((type, index) => (
          <span key={type} className={`welcome__piece piece piece--${index % 2 ? 'black' : 'white'}`} style={{ '--i': index }}>{glyphOf(type)}</span>
        ))}
      </div>
    </section>
  )
}
