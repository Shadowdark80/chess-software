import { glyphOf } from '../../architecture/domain/notation.js'

/** A player, their colour, whether it is their turn and the rival pieces they have captured. */
export default function PlayerCard({ player, color, active, captured = [], isMe = false }) {
  return (
    <div className={`player-card ${active ? 'player-card--active' : ''}`}>
      <span className={`player-card__avatar player-card__avatar--${color.toLowerCase()}`} aria-hidden="true">
        {player.name.slice(0, 1).toUpperCase()}
      </span>
      <div className="player-card__body">
        <span className="player-card__name">
          {player.name}
          {isMe && <span className="tag">Tú</span>}
        </span>
        <span className="player-card__captured" aria-label={`${captured.length} piezas capturadas`}>
          {captured.length === 0 ? <span className="muted">Sin capturas</span> : captured.map((type, index) => (
            <span key={`${type}-${index}`} className={`mini-piece mini-piece--${color === 'WHITE' ? 'black' : 'white'}`}>{glyphOf(type)}</span>
          ))}
        </span>
      </div>
      {active && <span className="player-card__turn">Mueve</span>}
    </div>
  )
}
