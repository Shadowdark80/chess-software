import { useState } from 'react'
import Board from '../components/Board.jsx'
import PlayerCard from '../components/PlayerCard.jsx'
import MoveList from '../components/MoveList.jsx'
import StatusBanner from '../components/StatusBanner.jsx'
import ConfirmButton from '../components/ConfirmButton.jsx'
import { useServices } from '../servicesContext.js'
import { useErrorHandler } from '../hooks/useErrorHandler.js'
import { navigate } from '../hooks/useHashRoute.js'
import { useLiveUpdates } from '../hooks/useLiveUpdates.js'
import { capturedPieces, parseBoard } from '../../architecture/domain/board.js'
import { opposite } from '../../architecture/domain/notation.js'
import { describeStatus } from '../../architecture/domain/status.js'

/**
 * A live game. The rival's moves arrive through realtime-service; while that connection is not open, the page
 * asks game-service every second. An older copy of the game never replaces a newer one.
 */
export default function GamePage({ route, player, onSessionExpired }) {
  const { games } = useServices()
  const onError = useErrorHandler(onSessionExpired)
  const [game, setGame] = useState(null)
  const apply = (incoming) => setGame((current) => games.newest(current, incoming))

  const live = useLiveUpdates(
    (onStatus) => games.watch(route.gameId, { onGame: apply, onStatus }),
    () => games.load(route.gameId).then(apply).catch((error) => {
      if (error.status !== 404) return
      onError(error)
      navigate('/')
    }),
    game?.status !== 'FINISHED')

  if (!game) return <div className="loading" role="status"><span className="pulse" />Cargando partida…</div>
  return <LiveGame game={game} player={player} onChange={apply} games={games} onError={onError} live={live} />
}

function LiveGame({ game, player, onChange, games, onError, live }) {
  const [selected, setSelected] = useState(null)
  const [pending, setPending] = useState(false)
  const myColor = games.colorOf(game, player)
  const board = parseBoard(game.board)
  const captured = capturedPieces(board)
  const myTurn = games.isMyTurn(game, myColor) && !pending
  const bottomColor = myColor ?? 'WHITE'
  const playerOf = (color) => (color === 'WHITE' ? game.whitePlayer : game.blackPlayer)

  const send = (action) => {
    setPending(true)
    action().then(onChange).catch(onError).finally(() => {
      setPending(false)
      setSelected(null)
    })
  }

  const onSquare = (square) => {
    if (!myTurn) return
    if (board[square]?.color === myColor) return setSelected(square === selected ? null : square)
    if (selected) send(() => games.move(game.id, player, selected, square))
  }

  const card = (color) => (
    <PlayerCard player={playerOf(color)} color={color} isMe={color === myColor}
      active={game.status === 'IN_PROGRESS' && game.turn === color} captured={captured[opposite(color)]} />
  )

  return (
    <section className="game">
      <div className="game__board">
        {card(opposite(bottomColor))}
        <Board board={board} orientation={bottomColor} selected={selected} lastMove={game.moves.at(-1)} onSquare={onSquare} interactive={myTurn}>
          {game.result && <ResultOverlay game={game} status={describeStatus(game, myColor)} />}
        </Board>
        {card(bottomColor)}
      </div>

      <aside className="game__side">
        <StatusBanner status={describeStatus(game, myColor)} />
        {game.status === 'IN_PROGRESS' && (
          <p className={`live live--${live ? 'on' : 'off'}`} role="status">
            <span className="live__dot" aria-hidden="true" />
            {live ? 'En directo' : 'Sin conexión en directo: se actualiza cada segundo'}
          </p>
        )}
        <div className="card card--tight">
          <div className="section-title"><h2>Movimientos</h2><span className="muted">{game.moves.length}</span></div>
          <MoveList moves={game.moves} />
        </div>
        <div className="game__actions">
          {myColor && game.status === 'IN_PROGRESS' && (
            <ConfirmButton label="Rendirse" question="¿Seguro que quieres rendirte?" confirmLabel="Sí, me rindo"
              disabled={pending} onConfirm={() => send(() => games.resign(game.id, player))} />
          )}
          <a className="button button--quiet" href="#/">Salir al inicio</a>
        </div>
      </aside>
    </section>
  )
}

function ResultOverlay({ game, status }) {
  return (
    <div className={`result result--${status.tone}`} role="dialog" aria-label={status.title}>
      <div className="result__panel">
        <strong className="result__title">{status.title}</strong>
        <span className="result__detail">{status.detail}</span>
        <div className="result__actions">
          <a className="button button--primary" href={`#/replay/${game.id}`}>Ver repetición</a>
          <a className="button button--secondary" href="#/">Nueva partida</a>
        </div>
      </div>
    </div>
  )
}
