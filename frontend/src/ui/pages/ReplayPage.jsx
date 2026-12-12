import { useEffect, useState } from 'react'
import Board from '../components/Board.jsx'
import MoveList from '../components/MoveList.jsx'
import { useServices } from '../servicesContext.js'
import { useToast } from '../hooks/toastContext.js'
import { navigate } from '../hooks/useHashRoute.js'
import { resultText } from '../../architecture/domain/notation.js'

const KEYS = { ArrowLeft: -1, ArrowRight: 1 }

/** Move-by-move replay of a finished game from the history. */
export default function ReplayPage({ route }) {
  const { history } = useServices()
  const toast = useToast()
  const [game, setGame] = useState(null)

  useEffect(() => {
    history.get(route.gameId).then(setGame).catch((error) => {
      toast(error)
      navigate('/history')
    })
  }, [history, route.gameId, toast])

  if (!game) return <div className="loading" role="status"><span className="pulse" />Cargando repetición…</div>
  return <Replay game={game} />
}

function Replay({ game }) {
  const { history } = useServices()
  const [step, setStep] = useState(game.moves.length)
  const [orientation, setOrientation] = useState('WHITE')
  const position = history.replay(game, step)
  const go = (target) => setStep(history.replay(game, target).step)

  useEffect(() => {
    const onKey = (event) => KEYS[event.key] && setStep((current) => history.replay(game, current + KEYS[event.key]).step)
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [game, history])

  return (
    <section className="game">
      <div className="game__board">
        <div className="replay__players">
          <span>{game.whitePlayer.name} <span className="muted">(blancas)</span></span>
          <span className="muted">vs</span>
          <span>{game.blackPlayer.name} <span className="muted">(negras)</span></span>
        </div>
        <Board board={position.board} orientation={orientation} lastMove={position.lastMove} />
        <div className="replay__controls" role="toolbar" aria-label="Controles de repetición">
          <button type="button" className="icon-button" aria-label="Principio" onClick={() => go(0)}>⏮&#xFE0E;</button>
          <button type="button" className="icon-button" aria-label="Movimiento anterior" onClick={() => go(step - 1)}>◀&#xFE0E;</button>
          <input type="range" className="replay__slider" min={0} max={game.moves.length} value={step}
            onChange={(event) => go(Number(event.target.value))} aria-label="Movimiento" />
          <button type="button" className="icon-button" aria-label="Movimiento siguiente" onClick={() => go(step + 1)}>▶&#xFE0E;</button>
          <button type="button" className="icon-button" aria-label="Final" onClick={() => go(game.moves.length)}>⏭&#xFE0E;</button>
        </div>
      </div>
      <aside className="game__side">
        <div className="status status--neutral">
          <span className="status__dot" aria-hidden="true" />
          <div>
            <strong className="status__title">Movimiento {position.step} de {game.moves.length}</strong>
            <span className="status__detail">{resultText(game.result)}</span>
          </div>
        </div>
        <div className="card card--tight">
          <div className="section-title"><h2>Movimientos</h2><span className="muted">usa ← →</span></div>
          <MoveList moves={game.moves} current={position.step} onSelect={go} />
        </div>
        <div className="game__actions">
          <button type="button" className="button button--secondary" onClick={() => setOrientation((side) => (side === 'WHITE' ? 'BLACK' : 'WHITE'))}>Girar tablero</button>
          <a className="button button--quiet" href="#/history">Volver al historial</a>
        </div>
      </aside>
    </section>
  )
}
