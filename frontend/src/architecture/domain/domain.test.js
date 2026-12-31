import { describe, expect, it } from 'vitest'
import { applyMove, boardAfter, capturedPieces, initialBoard, isDarkSquare, parseBoard, squaresFor, toApiBoard } from './board.js'
import { describePiece, glyphOf, movePairs, opposite, resultText, winnerOf } from './notation.js'
import { describeStatus } from './status.js'
import { isValidPassword } from './password.js'
import { isValidUsername } from './username.js'
import { newestGame, progressOf } from './progress.js'

const game = (overrides = {}) => ({ status: 'IN_PROGRESS', turn: 'WHITE', moves: [], ...overrides })

describe('board', () => {
  it('parses and serialises the API board', () => {
    const api = { e4: 'WHITE_PAWN', e8: 'BLACK_KING' }
    expect(parseBoard(api)).toEqual({ e4: { color: 'WHITE', type: 'PAWN' }, e8: { color: 'BLACK', type: 'KING' } })
    expect(toApiBoard(parseBoard(api))).toEqual(api)
    expect(parseBoard()).toEqual({})
  })

  it('builds the initial position', () => {
    const board = initialBoard()
    expect(Object.keys(board)).toHaveLength(32)
    expect(board.e1).toEqual({ color: 'WHITE', type: 'KING' })
    expect(board.d8).toEqual({ color: 'BLACK', type: 'QUEEN' })
    expect(board.a7).toEqual({ color: 'BLACK', type: 'PAWN' })
  })

  it('applies moves, captures and promotions without mutating', () => {
    const board = initialBoard()
    const next = applyMove(board, { from: 'e2', to: 'e4' })
    expect(next.e4).toEqual({ color: 'WHITE', type: 'PAWN' })
    expect(next.e2).toBeUndefined()
    expect(board.e2).toBeDefined()
    expect(applyMove({ a7: { color: 'WHITE', type: 'PAWN' } }, { from: 'a7', to: 'a8' }).a8.type).toBe('QUEEN')
    expect(applyMove({ h2: { color: 'BLACK', type: 'PAWN' } }, { from: 'h2', to: 'h1' }).h1.type).toBe('QUEEN')
    expect(applyMove(board, { from: 'e4', to: 'e5' })).toBe(board)
  })

  it('replays the first n moves', () => {
    const moves = [{ from: 'e2', to: 'e4' }, { from: 'e7', to: 'e5' }]
    expect(boardAfter(moves, 1).e4).toBeDefined()
    expect(boardAfter(moves, 1).e5).toBeUndefined()
    expect(boardAfter(moves, 0)).toEqual(initialBoard())
  })

  it('orders the squares for each side', () => {
    expect(squaresFor('WHITE')[0][0]).toBe('a8')
    expect(squaresFor('WHITE')[7][7]).toBe('h1')
    expect(squaresFor('BLACK')[0][0]).toBe('h1')
    expect(squaresFor('BLACK')[7][7]).toBe('a8')
  })

  it('knows the square colours', () => {
    expect(isDarkSquare('a1')).toBe(true)
    expect(isDarkSquare('b1')).toBe(false)
    expect(isDarkSquare('h8')).toBe(true)
    expect(isDarkSquare('h1')).toBe(false)
  })

  it('counts captured pieces per colour', () => {
    const board = initialBoard()
    delete board.d8
    delete board.a2
    delete board.b2
    expect(capturedPieces(board)).toEqual({ WHITE: ['PAWN', 'PAWN'], BLACK: ['QUEEN'] })
  })
})

describe('notation', () => {
  it('names pieces and colours', () => {
    expect(glyphOf('KNIGHT')).toBe('♞︎')
    expect(describePiece({ color: 'BLACK', type: 'QUEEN' })).toBe('dama de las negras')
    expect(opposite('WHITE')).toBe('BLACK')
    expect(opposite('BLACK')).toBe('WHITE')
  })

  it('groups moves in pairs', () => {
    const moves = [
      { number: 1, color: 'WHITE', from: 'e2', to: 'e4' },
      { number: 2, color: 'BLACK', from: 'e7', to: 'e5' },
      { number: 3, color: 'WHITE', from: 'g1', to: 'f3' },
    ]
    expect(movePairs(moves)).toEqual([
      { number: 1, white: 'e2-e4', black: 'e7-e5' },
      { number: 2, white: 'g1-f3', black: '' },
    ])
  })

  it('describes results', () => {
    expect(resultText({ outcome: 'BLACK_WINS', reason: 'CHECKMATE' })).toBe('Ganan las negras por jaque mate')
    expect(resultText({ outcome: 'DRAW', reason: 'STALEMATE' })).toBe('Tablas por rey ahogado')
    expect(winnerOf({ outcome: 'WHITE_WINS' })).toBe('WHITE')
    expect(winnerOf({ outcome: 'DRAW' })).toBeNull()
  })
})

describe('username', () => {
  it('follows the same rule as player-service', () => {
    expect(['Ana', 'bob_99', 'La-Dama', 'a'.repeat(20)].every(isValidUsername)).toBe(true)
    expect(['ab', 'a'.repeat(21), 'José', 'Ana López', 'ana!', ''].some(isValidUsername)).toBe(false)
  })
})

describe('password', () => {
  it('follows the same rule as authentication-service', () => {
    expect(['12345678', 'x'.repeat(64)].every(isValidPassword)).toBe(true)
    expect(['', '1234567', 'x'.repeat(65)].some(isValidPassword)).toBe(false)
  })
})

describe('status', () => {
  it('tells whose turn it is', () => {
    expect(describeStatus(game(), 'WHITE').tone).toBe('mine')
    expect(describeStatus(game(), 'BLACK').tone).toBe('theirs')
    expect(describeStatus(game({ turn: 'BLACK' }), null).title).toBe('Juegan las negras')
  })

  it('tells the end of the game from each point of view', () => {
    const finished = game({ status: 'FINISHED', result: { outcome: 'WHITE_WINS', reason: 'RESIGNATION' } })
    expect(describeStatus(finished, 'WHITE')).toMatchObject({ tone: 'win', title: '¡Has ganado!' })
    expect(describeStatus(finished, 'BLACK')).toMatchObject({ tone: 'lose', detail: 'Ganan las blancas por abandono' })
    expect(describeStatus(finished, null).tone).toBe('neutral')
    expect(describeStatus(game({ status: 'FINISHED', result: { outcome: 'DRAW', reason: 'STALEMATE' } }), 'WHITE').tone).toBe('draw')
  })
})

describe('progress', () => {
  const at = (moves, status = 'IN_PROGRESS', id = 'g1') => ({ id, status, moves: Array(moves).fill({}) })

  it('counts every move twice and the end once more', () => {
    expect([progressOf(at(0)), progressOf(at(3)), progressOf(at(3, 'FINISHED'))]).toEqual([0, 6, 7])
  })

  it('never replaces a game with an older copy of it', () => {
    expect(newestGame(null, at(1))).toEqual(at(1))
    expect(newestGame(at(2), at(1))).toEqual(at(2))
    expect(newestGame(at(2), at(3))).toEqual(at(3))
    expect(newestGame(at(2), at(2, 'FINISHED'))).toEqual(at(2, 'FINISHED'))
    expect(newestGame(at(2, 'FINISHED'), at(2))).toEqual(at(2, 'FINISHED'))
    expect(newestGame(at(5), at(0, 'IN_PROGRESS', 'g2'))).toEqual(at(0, 'IN_PROGRESS', 'g2'))
  })
})
