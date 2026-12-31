import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createMockGameAdapter } from '../../infrastructure/adapters/mock/MockGameAdapter.js'
import { createLocalRoomAdapter } from '../../infrastructure/adapters/local/LocalRoomAdapter.js'
import { createLocalHistoryAdapter } from '../../infrastructure/adapters/local/LocalHistoryAdapter.js'
import { createSessionPlayerAdapter } from '../../infrastructure/adapters/local/SessionPlayerAdapter.js'
import { createPlayerSession } from '../../infrastructure/adapters/local/playerSession.js'
import { createMemoryStorage } from '../../infrastructure/adapters/local/storageMap.js'
import { createPlayerUseCases } from './playerUseCases.js'
import { createRoomUseCases } from './roomUseCases.js'
import { createGameUseCases } from './gameUseCases.js'
import { createHistoryUseCases } from './historyUseCases.js'

const ana = { id: 'a', name: 'Ana' }
const bob = { id: 'b', name: 'Bob' }

let rooms, games, history

beforeEach(() => {
  const gameService = createMockGameAdapter({ newId: () => 'g1' })
  const historyPort = createLocalHistoryAdapter(createMemoryStorage())
  rooms = createRoomUseCases(createLocalRoomAdapter(gameService, createMemoryStorage()))
  games = createGameUseCases(gameService, historyPort)
  history = createHistoryUseCases(historyPort)
})

describe('players', () => {
  const PASSWORD = 'correct-horse'
  const createPlayers = () =>
    createPlayerUseCases(createSessionPlayerAdapter(createPlayerSession(createMemoryStorage()), () => 'p1'))

  it.each(['register', 'login'])('can %s with a trimmed name and leave', async (action) => {
    const players = createPlayers()
    expect(await players[action]('  Ana  ', PASSWORD)).toEqual({ id: 'p1', name: 'Ana' })
    expect(players.current()).toEqual({ id: 'p1', name: 'Ana' })
    expect(await players.isStillValid()).toBe(true)
    players.leave()
    expect(players.current()).toBeNull()
  })

  it.each([' ab ', 'José', 'Ana López', 'a'.repeat(21), '', undefined])('rejects the username %s', async (name) => {
    const players = createPlayers()
    await expect(players.register(name, PASSWORD)).rejects.toThrow('de 3 a 20 caracteres')
    expect(players.current()).toBeNull()
  })

  it.each(['short', 'x'.repeat(65), undefined])('rejects the password %s', async (password) => {
    const players = createPlayers()
    await expect(players.login('Ana', password)).rejects.toThrow('entre 8 y 64')
    expect(players.current()).toBeNull()
  })
})

describe('rooms and games', () => {
  it('connects two players with a code and lets them play', async () => {
    const room = await rooms.create(ana)
    const joined = await rooms.join(room.code, bob)
    const game = await games.load(joined.gameId)
    expect(games.colorOf(game, ana)).toBe('WHITE')
    expect(games.colorOf(game, bob)).toBe('BLACK')
    expect(games.colorOf(game, { id: 'x' })).toBeNull()
    expect(games.isMyTurn(game, 'WHITE')).toBe(true)
    const played = await games.move(game.id, ana, 'e2', 'e4')
    expect(games.isMyTurn(played, 'BLACK')).toBe(true)
  })

  it('needs a code to join', async () => {
    await expect(rooms.join('  ', bob)).rejects.toThrow('código')
  })

  it('closes a room', async () => {
    const room = await rooms.create(ana)
    expect(await rooms.close(room.code, ana)).toMatchObject({ status: 'CLOSED' })
  })

  it('lists rooms waiting for a rival', async () => {
    const room = await rooms.create(ana)
    expect((await rooms.listWaiting()).map((waiting) => waiting.code)).toEqual([room.code])
    expect((await rooms.find(room.code)).host).toEqual(ana)
  })

  it('archives a game when it finishes', async () => {
    const { gameId } = await rooms.join((await rooms.create(ana)).code, bob)
    await games.move(gameId, ana, 'e2', 'e4')
    expect(await history.list()).toEqual([])
    const finished = await games.resign(gameId, bob)
    expect(finished.result.outcome).toBe('WHITE_WINS')
    expect((await history.list()).map((game) => game.id)).toEqual(['g1'])
  })
})

describe('history replay', () => {
  it('shows the board after each step', async () => {
    const { gameId } = await rooms.join((await rooms.create(ana)).code, bob)
    await games.move(gameId, ana, 'e2', 'e4')
    await games.move(gameId, bob, 'e7', 'e5')
    const game = await games.resign(gameId, ana)
    const archived = await history.get(game.id)

    expect(history.replay(archived, 0)).toMatchObject({ step: 0, lastMove: null })
    expect(history.replay(archived, 1).board.e4).toEqual({ color: 'WHITE', type: 'PAWN' })
    expect(history.replay(archived, 1).board.e5).toBeUndefined()
    expect(history.replay(archived, 2).lastMove).toMatchObject({ from: 'e7', to: 'e5' })
    expect(history.replay(archived, 99).step).toBe(2)
    expect(history.replay(archived, -5).step).toBe(0)
  })
})

describe('live updates', () => {
  const fakeLive = () => {
    const watching = []
    return { watching, watch: (channel, id, handlers) => watching.push({ channel, id, handlers }) && (() => {}) }
  }

  it('watches a game, archives it when the notice says it finished, and keeps the newest copy', async () => {
    const live = fakeLive()
    const historyPort = createLocalHistoryAdapter(createMemoryStorage())
    const watched = createGameUseCases(createMockGameAdapter({ newId: () => 'g1' }), historyPort, live)
    const received = []
    watched.watch('g1', { onGame: (game) => received.push(game), onStatus: () => {} })

    const finished = { id: 'g1', status: 'FINISHED', moves: [], whitePlayer: ana, blackPlayer: bob, result: { outcome: 'WHITE_WINS', reason: 'RESIGNATION' } }
    live.watching[0].handlers.onData(finished)
    await vi.waitFor(() => expect(received).toEqual([finished]))

    expect(live.watching[0]).toMatchObject({ channel: 'games', id: 'g1' })
    expect((await historyPort.list()).map((game) => game.id)).toEqual(['g1'])
    expect(watched.newest(finished, { ...finished, status: 'IN_PROGRESS' })).toBe(finished)
  })

  it('watches a room by its code', () => {
    const live = fakeLive()
    const onRoom = vi.fn()
    createRoomUseCases(createLocalRoomAdapter(createMockGameAdapter(), createMemoryStorage()), live).watch('K7MXQ', { onRoom, onStatus: () => {} })
    live.watching[0].handlers.onData({ code: 'K7MXQ', status: 'PLAYING' })
    expect(live.watching[0]).toMatchObject({ channel: 'rooms', id: 'K7MXQ' })
    expect(onRoom).toHaveBeenCalledWith({ code: 'K7MXQ', status: 'PLAYING' })
  })
})
