import { useState } from 'react'
import { useServices } from '../servicesContext.js'
import { useToast } from '../hooks/toastContext.js'
import { glyphOf } from '../../architecture/domain/notation.js'
import { PASSWORD_HINT } from '../../architecture/domain/password.js'
import { USERNAME_HINT } from '../../architecture/domain/username.js'

const SHOWCASE = ['KING', 'QUEEN', 'ROOK', 'BISHOP', 'KNIGHT', 'PAWN']

const MODES = {
  login: { tab: 'Iniciar sesión', submit: 'Entrar', busy: 'Entrando…', autoComplete: 'current-password' },
  register: { tab: 'Crear cuenta', submit: 'Crear cuenta', busy: 'Creando…', autoComplete: 'new-password', hint: `${USERNAME_HINT} ${PASSWORD_HINT}` },
}

/** First screen of a tab: the player logs in or creates an account. */
export default function WelcomePage({ onEnter }) {
  return (
    <section className="welcome">
      <div className="welcome__copy">
        <p className="eyebrow">Ajedrez en línea entre dos jugadores</p>
        <h1 className="display">Crea una sala, comparte el código y <span className="accent">juega</span>.</h1>
        <p className="lead">Partidas por turnos validadas por el servidor, historial de partidas y repetición movimiento a movimiento.</p>
        <AccountForm onEnter={onEnter} />
      </div>
      <div className="welcome__art" aria-hidden="true">
        {SHOWCASE.map((type, index) => (
          <span key={type} className={`welcome__piece piece piece--${index % 2 ? 'black' : 'white'}`} style={{ '--i': index }}>{glyphOf(type)}</span>
        ))}
      </div>
    </section>
  )
}

function AccountForm({ onEnter }) {
  const { players } = useServices()
  const toast = useToast()
  const [mode, setMode] = useState('login')
  const [name, setName] = useState('')
  const [password, setPassword] = useState('')
  const [busy, setBusy] = useState(false)
  const texts = MODES[mode]

  const submit = async (event) => {
    event.preventDefault()
    setBusy(true)
    try {
      onEnter(await players[mode](name, password))
    } catch (error) {
      toast({ tone: 'error', title: 'No has podido entrar', message: error.message })
      setBusy(false)
    }
  }

  return (
    <form className="welcome__form card" onSubmit={submit}>
      <div className="segmented" role="group" aria-label="Acceso">
        {Object.entries(MODES).map(([key, { tab }]) => (
          <button key={key} type="button" className="segmented__option" aria-pressed={key === mode} onClick={() => setMode(key)}>{tab}</button>
        ))}
      </div>
      <label htmlFor="player-name" className="label">Usuario</label>
      <input id="player-name" className="input" value={name} onChange={(event) => setName(event.target.value)}
        maxLength={20} autoComplete="username" autoCapitalize="none" autoFocus />
      <label htmlFor="player-password" className="label">Contraseña</label>
      <input id="player-password" className="input" type="password" value={password} onChange={(event) => setPassword(event.target.value)}
        maxLength={64} autoComplete={texts.autoComplete} />
      {texts.hint && <p className="hint">{texts.hint}</p>}
      <button type="submit" className="button button--primary button--wide" disabled={busy}>{busy ? texts.busy : texts.submit}</button>
      <p className="hint">Cada pestaña del navegador es un jugador distinto: abre otra y entra con otra cuenta para jugar contra ti mismo.</p>
    </form>
  )
}
