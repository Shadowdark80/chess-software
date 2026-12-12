import { isDarkSquare, squaresFor } from '../../architecture/domain/board.js'
import { describePiece, glyphOf } from '../../architecture/domain/notation.js'
import './Board.css'

/**
 * The chess board. It knows nothing about the network: it draws `board` ({"e4": {color, type}})
 * from the side of `orientation` and reports clicks through `onSquare`.
 */
export default function Board({ board, orientation = 'WHITE', selected = null, lastMove = null, onSquare, interactive = false, children }) {
  const rows = squaresFor(orientation)
  return (
    <div className="board-frame">
      <div className={`board ${interactive ? 'board--interactive' : ''}`} role="grid" aria-label="Tablero de ajedrez">
        {rows.map((row, rowIndex) => (
          <div className="board__row" role="row" key={row[0]}>
            {row.map((square, columnIndex) => (
              <Square
                key={square}
                square={square}
                piece={board[square]}
                selected={selected === square}
                highlighted={lastMove?.from === square || lastMove?.to === square}
                rankLabel={columnIndex === 0 ? square[1] : null}
                fileLabel={rowIndex === 7 ? square[0] : null}
                onClick={interactive ? () => onSquare?.(square) : undefined}
              />
            ))}
          </div>
        ))}
      </div>
      {children}
    </div>
  )
}

function Square({ square, piece, selected, highlighted, rankLabel, fileLabel, onClick }) {
  const classes = [
    'square',
    isDarkSquare(square) ? 'square--dark' : 'square--light',
    highlighted && 'square--last',
    selected && 'square--selected',
  ].filter(Boolean).join(' ')
  const label = piece ? `${square}, ${describePiece(piece)}` : square
  return (
    <button type="button" role="gridcell" className={classes} aria-label={label} aria-pressed={selected} onClick={onClick} disabled={!onClick}>
      {rankLabel && <span className="square__rank">{rankLabel}</span>}
      {fileLabel && <span className="square__file">{fileLabel}</span>}
      {piece && <span className={`piece piece--${piece.color.toLowerCase()}`} aria-hidden="true">{glyphOf(piece.type)}</span>}
    </button>
  )
}
