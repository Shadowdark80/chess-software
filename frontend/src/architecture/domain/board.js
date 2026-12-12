// Pure helpers about the board. They never talk to the network.

export const FILES = ['a', 'b', 'c', 'd', 'e', 'f', 'g', 'h']
export const RANKS = [1, 2, 3, 4, 5, 6, 7, 8]

const BACK_RANK = ['ROOK', 'KNIGHT', 'BISHOP', 'QUEEN', 'KING', 'BISHOP', 'KNIGHT', 'ROOK']
const LAST_RANK = { WHITE: '8', BLACK: '1' }
const INITIAL_COUNT = { PAWN: 8, KNIGHT: 2, BISHOP: 2, ROOK: 2, QUEEN: 1, KING: 1 }
const PIECE_ORDER = ['QUEEN', 'ROOK', 'BISHOP', 'KNIGHT', 'PAWN']

/** Turns the API board ({"e4": "WHITE_PAWN"}) into {"e4": {color, type}}. */
export function parseBoard(apiBoard = {}) {
  return Object.fromEntries(
    Object.entries(apiBoard).map(([square, code]) => {
      const [color, type] = code.split('_')
      return [square, { color, type }]
    }),
  )
}

/** The inverse of parseBoard: {"e4": {color, type}} to {"e4": "WHITE_PAWN"}. */
export function toApiBoard(board) {
  return Object.fromEntries(Object.entries(board).map(([square, piece]) => [square, `${piece.color}_${piece.type}`]))
}

export function initialBoard() {
  const row = (rank, color, typeAt) =>
    FILES.map((file, index) => [`${file}${rank}`, { color, type: typeAt(index) }])
  return Object.fromEntries([
    ...row(1, 'WHITE', (index) => BACK_RANK[index]),
    ...row(2, 'WHITE', () => 'PAWN'),
    ...row(7, 'BLACK', () => 'PAWN'),
    ...row(8, 'BLACK', (index) => BACK_RANK[index]),
  ])
}

/** Moves a piece without validating rules (the backend already did). Pawns reaching the last rank become queens. */
export function applyMove(board, { from, to }) {
  const piece = board[from]
  if (!piece) return board
  const next = { ...board }
  delete next[from]
  next[to] = isPromotion(piece, to) ? { ...piece, type: 'QUEEN' } : piece
  return next
}

function isPromotion(piece, square) {
  return piece.type === 'PAWN' && square.endsWith(LAST_RANK[piece.color])
}

/** Board after the first `count` moves, used to replay a game. */
export function boardAfter(moves, count) {
  return moves.slice(0, count).reduce(applyMove, initialBoard())
}

/** Rows of square names from the top of the screen to the bottom, as the given colour sees the board. */
export function squaresFor(orientation) {
  const ranks = orientation === 'BLACK' ? RANKS : [...RANKS].reverse()
  const files = orientation === 'BLACK' ? [...FILES].reverse() : FILES
  return ranks.map((rank) => files.map((file) => `${file}${rank}`))
}

export function isDarkSquare(square) {
  const fileIndex = FILES.indexOf(square[0])
  const rank = Number(square[1])
  return (fileIndex + rank) % 2 === 1
}

/** Pieces each colour has lost, most valuable first. */
export function capturedPieces(board) {
  const pieces = Object.values(board)
  const missing = (color) =>
    PIECE_ORDER.flatMap((type) => {
      const left = pieces.filter((piece) => piece.color === color && piece.type === type).length
      return Array(Math.max(INITIAL_COUNT[type] - left, 0)).fill(type)
    })
  return { WHITE: missing('WHITE'), BLACK: missing('BLACK') }
}
