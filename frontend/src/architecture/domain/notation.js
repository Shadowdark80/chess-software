// Text helpers to show pieces, moves and results.

// U+FE0E asks for the text (not emoji) presentation of the glyph.
const GLYPHS = { KING: '♚', QUEEN: '♛', ROOK: '♜', BISHOP: '♝', KNIGHT: '♞', PAWN: '♟' }
const PIECE_NAMES = { KING: 'rey', QUEEN: 'dama', ROOK: 'torre', BISHOP: 'alfil', KNIGHT: 'caballo', PAWN: 'peón' }
const COLOR_NAMES = { WHITE: 'blancas', BLACK: 'negras' }
const WINNER = { WHITE_WINS: 'WHITE', BLACK_WINS: 'BLACK', DRAW: null }
const REASONS = { CHECKMATE: 'jaque mate', STALEMATE: 'rey ahogado', RESIGNATION: 'abandono' }

export function glyphOf(type) {
  return `${GLYPHS[type]}︎`
}

export function describePiece(piece) {
  return `${PIECE_NAMES[piece.type]} de las ${COLOR_NAMES[piece.color]}`
}

export function colorName(color) {
  return COLOR_NAMES[color]
}

export function opposite(color) {
  return color === 'WHITE' ? 'BLACK' : 'WHITE'
}

/** [{number: 1, white: 'e2-e4', black: 'e7-e5'}, ...] */
export function movePairs(moves) {
  return moves
    .filter((move) => move.color === 'WHITE')
    .map((white) => ({
      number: Math.ceil(white.number / 2),
      white: `${white.from}-${white.to}`,
      black: formatMove(moves.find((move) => move.number === white.number + 1)),
    }))
}

function formatMove(move) {
  return move ? `${move.from}-${move.to}` : ''
}

export function winnerOf(result) {
  return WINNER[result.outcome]
}

/** "Ganan las blancas por jaque mate" / "Tablas por rey ahogado" */
export function resultText(result) {
  const winner = winnerOf(result)
  const reason = REASONS[result.reason]
  return winner ? `Ganan las ${COLOR_NAMES[winner]} por ${reason}` : `Tablas por ${reason}`
}
