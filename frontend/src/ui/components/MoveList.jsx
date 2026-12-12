import { useEffect, useRef } from 'react'
import { movePairs } from '../../architecture/domain/notation.js'

/** Moves in pairs (white, black). With `onSelect`, clicking a move jumps to it in a replay. */
export default function MoveList({ moves, current = moves.length, onSelect }) {
  const list = useRef(null)
  useEffect(() => {
    if (list.current) list.current.scrollTop = list.current.scrollHeight
  }, [moves.length])

  if (moves.length === 0) return <p className="muted move-list__empty">Todavía no hay movimientos.</p>

  return (
    <ol className="move-list" ref={list}>
      {movePairs(moves).map((pair) => (
        <li key={pair.number} className="move-list__row">
          <span className="move-list__number">{pair.number}.</span>
          <MoveCell text={pair.white} index={pair.number * 2 - 1} current={current} onSelect={onSelect} />
          <MoveCell text={pair.black} index={pair.number * 2} current={current} onSelect={onSelect} />
        </li>
      ))}
    </ol>
  )
}

function MoveCell({ text, index, current, onSelect }) {
  if (!text) return <span />
  const className = `move-list__move ${index === current ? 'move-list__move--current' : ''}`
  return onSelect
    ? <button type="button" className={className} onClick={() => onSelect(index)}>{text}</button>
    : <span className={className}>{text}</span>
}
