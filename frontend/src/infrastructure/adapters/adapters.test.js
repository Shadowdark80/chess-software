import { describe, expect, it, vi } from 'vitest'
import { createGameHttpAdapter } from './http/GameHttpAdapter.js'
import { createAuthenticationHttpAdapter } from './http/AuthenticationHttpAdapter.js'
import { createRoomHttpAdapter } from './http/RoomHttpAdapter.js'
import { createHistoryHttpAdapter } from './http/HistoryHttpAdapter.js'
import { createMockGameAdapter } from './mock/MockGameAdapter.js'
import { createNoLiveUpdatesAdapter } from './mock/NoLiveUpdatesAdapter.js'
import { createWebSocketLiveAdapter } from './websocket/WebSocketLiveAdapter.js'
import { createLocalRoomAdapter } from './local/LocalRoomAdapter.js'
import { createLocalHistoryAdapter } from './local/LocalHistoryAdapter.js'
import { createSessionPlayerAdapter } from './local/SessionPlayerAdapter.js'
import { createPlayerSession } from './local/playerSession.js'
import { createMemoryStorage, createStorageMap } from './local/storageMap.js'

const ana = { id: 'a', name: 'Ana' }
const bob = { id: 'b', name: 'Bob' }
const response = (status, body) => ({ ok: status < 400, status, json: async () => body })

describe('GameHttpAdapter', () => {
  it('sends the game-service contract', async () => {
    const fetchFn = vi.fn(async () => response(200, { id: 'g1' }))
    const games = createGameHttpAdapter({ token: () => 'jwt', fetchFn })
    await games.create(ana, bob)
    await games.get('g1')
    await games.move('g1', 'a', 'e2', 'e4')
    await games.resign('g1', 'b')
    expect(fetchFn.mock.calls.every(([, options]) => options.headers.Authorization === 'Bearer jwt')).toBe(true)
    expect(fetchFn.mock.calls.map(([url, options]) => [url, options.method, options.body])).toEqual([
      ['/api/games', 'POST', JSON.stringify({ whitePlayer: ana, blackPlayer: bob })],
      ['/api/games/g1', 'GET', undefined],
      ['/api/games/g1/moves', 'POST', JSON.stringify({ from: 'e2', to: 'e4' })],
      ['/api/games/g1/resign', 'POST', '{}'],
    ])
  })

  it('turns error bodies into errors with status', async () => {
    const games = createGameHttpAdapter({ fetchFn: async () => response(422, { status: 422, message: 'Invalid move e2-e5' }) })
    await expect(games.move('g1', 'a', 'e2', 'e5')).rejects.toMatchObject({ status: 422, message: 'Invalid move e2-e5' })
  })

  it('tells that the session has expired', async () => {
    const games = createGameHttpAdapter({ fetchFn: async () => response(401, { message: 'Invalid or expired token.' }) })
    await expect(games.resign('g1', 'a')).rejects.toMatchObject({ status: 401, message: expect.stringContaining('sesión ha caducado') })
  })

  it('reports a backend that is down', async () => {
    const games = createGameHttpAdapter({ fetchFn: async () => { throw new TypeError('Failed to fetch') } })
    await expect(games.get('g1')).rejects.toMatchObject({ status: 503 })
  })

  it('reports a service that is down behind the gateway', async () => {
    const games = createGameHttpAdapter({ fetchFn: async () => response(502, {}) })
    await expect(games.get('g1')).rejects.toMatchObject({ status: 503, message: expect.stringContaining('game-service') })
  })

  it('survives error responses without a JSON body', async () => {
    const games = createGameHttpAdapter({ fetchFn: async () => ({ ok: false, status: 500, json: async () => { throw new Error('no json') } }) })
    await expect(games.get('g1')).rejects.toMatchObject({ status: 500, message: 'Error 500' })
  })
})

describe('AuthenticationHttpAdapter', () => {
  const opened = { token: 'jwt', player: { id: 'uuid-1', username: 'Ana' } }
  const setup = (...responses) => {
    const fetchFn = vi.fn()
    responses.forEach((next) => fetchFn.mockResolvedValueOnce(next))
    const storage = createMemoryStorage()
    const session = createPlayerSession(storage)
    return { fetchFn, storage, session, identity: createAuthenticationHttpAdapter(session, { fetchFn }) }
  }

  it.each(['register', 'login'])('can %s and remembers the player and the token, not the password', async (action) => {
    const { fetchFn, storage, session, identity } = setup(response(200, opened))
    expect(await identity[action]('Ana', 'correct-horse')).toEqual({ id: 'uuid-1', name: 'Ana' })
    const [url, options] = fetchFn.mock.calls[0]
    expect([url, options.method, options.body]).toEqual([`/api/auth/${action}`, 'POST', JSON.stringify({ username: 'Ana', password: 'correct-horse' })])
    expect(identity.current()).toEqual({ id: 'uuid-1', name: 'Ana' })
    expect(session.token()).toBe('jwt')
    expect(storage.getItem('chess.session')).not.toContain('correct-horse')
    identity.forget()
    expect([identity.current(), session.token()]).toEqual([null, null])
  })

  it('explains the errors of each action', async () => {
    const { identity } = setup(response(409, { message: 'taken' }), response(401, { message: 'invalid' }), response(400, { message: 'bad data' }))
    await expect(identity.register('Ana', 'x')).rejects.toMatchObject({ status: 409, message: expect.stringContaining('ya está en uso') })
    await expect(identity.login('Ana', 'x')).rejects.toMatchObject({ status: 401, message: 'Usuario o contraseña incorrectos.' })
    await expect(identity.login('Ana', 'x')).rejects.toMatchObject({ status: 400, message: 'bad data' })
    expect(identity.current()).toBeNull()
  })

  it('checks whether the session is still valid', async () => {
    const { fetchFn, identity } = setup(response(200, opened), response(200, {}), response(401, {}), response(503, {}))
    await identity.login('Ana', 'correct-horse')
    expect(await identity.isStillValid()).toBe(true)
    expect(fetchFn.mock.calls[1]).toEqual(['/api/auth/me', { method: 'GET', headers: { Authorization: 'Bearer jwt' } }])
    expect(await identity.isStillValid()).toBe(false)
    expect(await identity.isStillValid()).toBe(true)
  })

  it('names the service that is down', async () => {
    const { identity } = setup(response(502, {}))
    await expect(identity.login('Ana', 'x')).rejects.toMatchObject({ status: 503, message: expect.stringContaining('authentication-service') })
  })
})

describe('MockGameAdapter', () => {
  const create = () => createMockGameAdapter({ newId: () => 'g1', now: () => '2026-12-09T12:00:00Z' })

  it('creates a game in progress with the standard board', async () => {
    const game = await create().create(ana, bob)
    expect(game).toMatchObject({ id: 'g1', status: 'IN_PROGRESS', turn: 'WHITE', moves: [] })
    expect(game.board.e1).toBe('WHITE_KING')
  })

  it('plays moves in turn', async () => {
    const games = create()
    await games.create(ana, bob)
    const game = await games.move('g1', 'a', 'e2', 'e4')
    expect(game.turn).toBe('BLACK')
    expect(game.moves).toEqual([{ number: 1, color: 'WHITE', from: 'e2', to: 'e4' }])
    expect(game.board.e4).toBe('WHITE_PAWN')
  })

  it('rejects what game-service would reject', async () => {
    const games = create()
    await games.create(ana, bob)
    await expect(games.get('nope')).rejects.toMatchObject({ status: 404 })
    await expect(games.move('g1', 'b', 'e7', 'e5')).rejects.toMatchObject({ status: 409 })
    await expect(games.move('g1', 'x', 'e2', 'e4')).rejects.toMatchObject({ status: 409 })
    await expect(games.move('g1', 'a', 'e7', 'e5')).rejects.toMatchObject({ status: 422 })
  })

  it('resigns and then refuses more moves', async () => {
    const games = create()
    await games.create(ana, bob)
    const game = await games.resign('g1', 'a')
    expect(game).toMatchObject({ status: 'FINISHED', result: { outcome: 'BLACK_WINS', reason: 'RESIGNATION' } })
    expect((await games.create(ana, bob)) && (await games.resign('g1', 'b')).result.outcome).toBe('WHITE_WINS')
    await expect(games.move('g1', 'a', 'e2', 'e4')).rejects.toMatchObject({ status: 409 })
  })

  it('can share its games through a storage map', async () => {
    const storage = createMemoryStorage()
    const first = createMockGameAdapter({ games: createStorageMap(storage, 'games'), newId: () => 'g1' })
    const second = createMockGameAdapter({ games: createStorageMap(storage, 'games') })
    await first.create(ana, bob)
    expect((await second.get('g1')).whitePlayer).toEqual(ana)
  })
})

describe('RoomHttpAdapter', () => {
  it('sends the room-service contract with the token', async () => {
    const fetchFn = vi.fn(async () => response(200, { code: 'ABC23' }))
    const rooms = createRoomHttpAdapter({ token: () => 'jwt', fetchFn })
    await rooms.create(ana)
    await rooms.join(' abc23 ', bob)
    await rooms.close('ABC23', ana)
    await rooms.find('abc23')
    await rooms.listWaiting()
    expect(fetchFn.mock.calls.every(([, options]) => options.headers.Authorization === 'Bearer jwt')).toBe(true)
    expect(fetchFn.mock.calls.map(([url, options]) => [url, options.method])).toEqual([
      ['/api/rooms', 'POST'], ['/api/rooms/ABC23/join', 'POST'], ['/api/rooms/ABC23/close', 'POST'],
      ['/api/rooms/ABC23', 'GET'], ['/api/rooms', 'GET'],
    ])
  })

  it('explains the errors of room-service in Spanish', async () => {
    const answers = [
      response(404, { message: 'Room ZZZZZ does not exist.' }), response(400, { message: 'Invalid room code' }),
      response(409, { message: 'Room ABC23 is not waiting for a rival' }), response(409, { message: 'You already have room ABC23 waiting for a rival.' }),
      response(409, { message: 'This is your own room: share the code' }), response(502, { message: 'game-service is not available.' }),
      response(500, { message: 'Unexpected error.' }),
    ]
    const fetchFn = vi.fn(async () => answers.shift())
    const rooms = createRoomHttpAdapter({ fetchFn })
    await expect(rooms.find('ZZZZZ')).rejects.toMatchObject({ status: 404, message: 'No existe ninguna sala con ese código.' })
    await expect(rooms.find('ab')).rejects.toMatchObject({ status: 400, message: expect.stringContaining('5 letras') })
    await expect(rooms.join('ABC23', bob)).rejects.toMatchObject({ status: 409, message: 'Esa sala ya no está esperando rival.' })
    await expect(rooms.create(ana)).rejects.toMatchObject({ status: 409, message: 'Ya tienes la sala ABC23 esperando rival.' })
    await expect(rooms.join('ABC23', ana)).rejects.toMatchObject({ status: 409, message: expect.stringContaining('es tuya') })
    await expect(rooms.join('ABC23', bob)).rejects.toMatchObject({ status: 502, message: expect.stringContaining('partidas no responde') })
    await expect(rooms.listWaiting()).rejects.toMatchObject({ status: 500, message: 'Unexpected error.' })
  })
})

describe('HistoryHttpAdapter', () => {
  const archived = { id: 'g1', whitePlayer: ana, blackPlayer: bob, result: { outcome: 'BLACK_WINS', reason: 'CHECKMATE' },
    moves: [], startedAt: '2026-12-26T10:00:00Z', finishedAt: '2026-12-26T10:01:00Z' }

  it('lists the games of the connected player with the names of game-service', async () => {
    const fetchFn = vi.fn(async () => response(200, [archived]))
    const history = createHistoryHttpAdapter({ playerId: () => 'a b', fetchFn })
    expect(await history.list()).toEqual([{ ...archived, status: 'FINISHED', createdAt: archived.startedAt, updatedAt: archived.finishedAt }])
    expect(fetchFn.mock.calls[0][0]).toBe('/api/history/games?playerId=a%20b')
    await createHistoryHttpAdapter({ fetchFn }).list()
    expect(fetchFn.mock.calls[1][0]).toBe('/api/history/games')
    await history.save(archived)
    expect(fetchFn).toHaveBeenCalledTimes(2)
  })

  it('waits a moment for a game that has just finished', async () => {
    const answers = [response(404, { message: 'Game g1 is not in the history.' }), response(200, archived)]
    const fetchFn = vi.fn(async () => answers.shift())
    const history = createHistoryHttpAdapter({ fetchFn, retryDelayMs: 1 })
    expect((await history.get('g1')).updatedAt).toBe(archived.finishedAt)
    expect(fetchFn.mock.calls.map(([url]) => url)).toEqual(['/api/history/games/g1', '/api/history/games/g1'])
  })

  it('explains in Spanish a game that never arrives, and passes on other errors', async () => {
    const fetchFn = vi.fn(async () => response(404, { message: 'Game g9 is not in the history.' }))
    const history = createHistoryHttpAdapter({ fetchFn, retries: 2, retryDelayMs: 1 })
    await expect(history.get('g9')).rejects.toMatchObject({ status: 404, message: expect.stringContaining('aún no está en el historial') })
    expect(fetchFn).toHaveBeenCalledTimes(3)
    const down = createHistoryHttpAdapter({ fetchFn: vi.fn(async () => { throw new TypeError('Failed to fetch') }) })
    await expect(down.get('g1')).rejects.toMatchObject({ status: 503, message: expect.stringContaining('history-service') })
  })
})

describe('LocalRoomAdapter', () => {
  const setup = () => {
    const games = createMockGameAdapter({ newId: () => 'g1' })
    const sequence = [0.1, 0.2, 0.3, 0.4, 0.5]
    let index = 0
    const random = () => sequence[index++ % sequence.length]
    return createLocalRoomAdapter(games, createMemoryStorage(), { now: () => '2026-12-09T12:00:00Z', random })
  }

  it('creates a room with a 5 character code', async () => {
    const room = await setup().create(ana)
    expect(room.code).toMatch(/^[A-Z2-9]{5}$/)
    expect(room).toMatchObject({ host: ana, guest: null, status: 'WAITING', gameId: null })
  })

  it('creates the game when the guest joins', async () => {
    const rooms = setup()
    const { code } = await rooms.create(ana)
    expect(await rooms.listWaiting()).toHaveLength(1)
    const joined = await rooms.join(code.toLowerCase(), bob)
    expect(joined).toMatchObject({ guest: bob, status: 'PLAYING', gameId: 'g1' })
    expect(await rooms.find(code)).toEqual(joined)
    expect(await rooms.listWaiting()).toEqual([])
  })

  it('refuses unknown, own or full rooms', async () => {
    const rooms = setup()
    const { code } = await rooms.create(ana)
    await expect(rooms.join('ZZZZZ', bob)).rejects.toMatchObject({ status: 404 })
    await expect(rooms.join(code, ana)).rejects.toMatchObject({ status: 409 })
    await rooms.join(code, bob)
    await expect(rooms.join(code, { id: 'c', name: 'Carla' })).rejects.toMatchObject({ status: 409 })
  })

  it('lets only the host close a waiting room', async () => {
    const rooms = setup()
    const { code } = await rooms.create(ana)
    await expect(rooms.close(code, bob)).rejects.toMatchObject({ status: 403 })
    expect(await rooms.close(code, ana)).toMatchObject({ status: 'CLOSED' })
    expect(await rooms.listWaiting()).toEqual([])
    await expect(rooms.close(code, ana)).rejects.toMatchObject({ status: 409 })
    await expect(rooms.join(code, bob)).rejects.toMatchObject({ status: 409 })
  })
})

describe('LocalHistoryAdapter and SessionPlayerAdapter', () => {
  it('keeps finished games, newest first', async () => {
    const history = createLocalHistoryAdapter(createMemoryStorage())
    await history.save({ id: 'old', updatedAt: '2026-12-01T00:00:00Z' })
    await history.save({ id: 'new', updatedAt: '2026-12-09T00:00:00Z' })
    expect((await history.list()).map((game) => game.id)).toEqual(['new', 'old'])
    expect((await history.get('old')).id).toBe('old')
    await expect(history.get('none')).rejects.toMatchObject({ status: 404 })
  })

  it('remembers the player of the tab', async () => {
    const identity = createSessionPlayerAdapter(createPlayerSession(createMemoryStorage()), () => 'p1')
    expect(identity.current()).toBeNull()
    expect(await identity.login('Ana', 'any-password')).toEqual({ id: 'p1', name: 'Ana' })
    expect(identity.current()).toEqual({ id: 'p1', name: 'Ana' })
    identity.forget()
    expect(identity.current()).toBeNull()
  })
})

describe('WebSocketLiveAdapter', () => {
  class FakeSocket {
    static opened = []
    constructor(url) {
      this.url = url
      this.closed = false
      FakeSocket.opened.push(this)
    }
    close() {
      this.closed = true
    }
  }
  const timers = []
  const live = () => createWebSocketLiveAdapter({
    baseUrl: 'ws://chess.test/ws', WebSocketImpl: FakeSocket, retryDelaysMs: [10, 20],
    setTimer: (callback, delay) => timers.push({ callback, delay }) && timers.length, clearTimer: vi.fn(),
  })
  const notice = (data, id = 'g1', channel = 'games') => ({ data: JSON.stringify({ channel, id, event: 'GAME_UPDATED', data }) })

  it('subscribes to the channel and forwards only its notices', () => {
    FakeSocket.opened = []
    const onData = vi.fn()
    const onStatus = vi.fn()
    live().watch('games', 'g 1', { onData, onStatus })
    const [socket] = FakeSocket.opened
    expect(socket.url).toBe('ws://chess.test/ws/games/g%201')

    socket.onopen()
    socket.onmessage(notice({ moves: [1] }, 'g 1'))
    socket.onmessage(notice({ moves: [2] }, 'other'))
    socket.onmessage(notice({ moves: [3] }, 'g 1', 'rooms'))
    socket.onmessage({ data: 'not json' })

    expect(onStatus).toHaveBeenCalledWith(true)
    expect(onData.mock.calls).toEqual([[{ moves: [1] }]])
  })

  it('reconnects with growing waits after the connection drops, and stops when asked', () => {
    FakeSocket.opened = []
    timers.length = 0
    const onStatus = vi.fn()
    const stop = live().watch('rooms', 'K7MXQ', { onData: vi.fn(), onStatus })

    FakeSocket.opened[0].onclose()
    timers[0].callback()
    FakeSocket.opened[1].onclose()
    timers[1].callback()
    FakeSocket.opened[2].onclose()
    expect(timers.map((timer) => timer.delay)).toEqual([10, 20, 20])
    expect(onStatus.mock.calls).toEqual([[false], [false], [false]])

    timers[2].callback()
    FakeSocket.opened[3].onopen()
    FakeSocket.opened[3].onclose()
    expect(timers[3].delay).toBe(10)

    timers[3].callback()
    stop()
    expect(FakeSocket.opened[4].closed).toBe(true)
    expect(FakeSocket.opened[4].onclose).toBeNull()
  })

  it('reports no live connection when the browser has no WebSocket, and so does the demo adapter', () => {
    for (const adapter of [createWebSocketLiveAdapter({ baseUrl: 'ws://x', WebSocketImpl: null }), createNoLiveUpdatesAdapter()]) {
      const onStatus = vi.fn()
      const stop = adapter.watch('games', 'g1', { onData: vi.fn(), onStatus })
      expect(onStatus).toHaveBeenCalledWith(false)
      expect(stop).not.toThrow()
    }
  })
})
