import { useEffect, useState } from 'react'
import { useServices } from '../servicesContext.js'
import { resultText, winnerOf } from '../../architecture/domain/notation.js'

const DATE = new Intl.DateTimeFormat('es-ES', { dateStyle: 'medium', timeStyle: 'short' })

/** Finished games this browser has seen, newest first. */
export default function HistoryPage() {
  const { history } = useServices()
  const [games, setGames] = useState(null)

  useEffect(() => {
    history.list().then(setGames)
  }, [history])

  return (
    <section className="history">
      <header className="page-header">
        <p className="eyebrow">Historial</p>
        <h1 className="title">Partidas terminadas</h1>
      </header>
      {games?.length === 0 && <p className="card muted empty">Aún no has terminado ninguna partida. Cuando acabe una, aparecerá aquí para que puedas repetirla.</p>}
      <ul className="history__list">
        {games?.map((game) => <HistoryItem key={game.id} game={game} />)}
      </ul>
    </section>
  )
}

function HistoryItem({ game }) {
  const winner = winnerOf(game.result)
  return (
    <li>
      <a className="card history-item" href={`#/replay/${game.id}`}>
        <span className="history-item__players">
          <span className={winner === 'WHITE' ? 'winner' : ''}>{game.whitePlayer.name}</span>
          <span className="muted">vs</span>
          <span className={winner === 'BLACK' ? 'winner' : ''}>{game.blackPlayer.name}</span>
        </span>
        <span className="history-item__result">{resultText(game.result)}</span>
        <span className="history-item__meta muted">{game.moves.length} movimientos · {DATE.format(new Date(game.updatedAt))}</span>
        <span className="history-item__cta">Ver repetición →</span>
      </a>
    </li>
  )
}
