import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './ui/styles/global.css'
import App from './ui/App.jsx'
import { ServicesContext } from './ui/servicesContext.js'
import { createGameHttpAdapter } from './infrastructure/adapters/http/GameHttpAdapter.js'
import { createRoomHttpAdapter } from './infrastructure/adapters/http/RoomHttpAdapter.js'
import { createHistoryHttpAdapter } from './infrastructure/adapters/http/HistoryHttpAdapter.js'
import { createAuthenticationHttpAdapter } from './infrastructure/adapters/http/AuthenticationHttpAdapter.js'
import { createMockGameAdapter } from './infrastructure/adapters/mock/MockGameAdapter.js'
import { createNoLiveUpdatesAdapter } from './infrastructure/adapters/mock/NoLiveUpdatesAdapter.js'
import { createWebSocketLiveAdapter } from './infrastructure/adapters/websocket/WebSocketLiveAdapter.js'
import { createLocalRoomAdapter } from './infrastructure/adapters/local/LocalRoomAdapter.js'
import { createLocalHistoryAdapter } from './infrastructure/adapters/local/LocalHistoryAdapter.js'
import { createSessionPlayerAdapter } from './infrastructure/adapters/local/SessionPlayerAdapter.js'
import { createPlayerSession } from './infrastructure/adapters/local/playerSession.js'
import { createStorageMap } from './infrastructure/adapters/local/storageMap.js'
import { createPlayerUseCases } from './architecture/application/playerUseCases.js'
import { createRoomUseCases } from './architecture/application/roomUseCases.js'
import { createGameUseCases } from './architecture/application/gameUseCases.js'
import { createHistoryUseCases } from './architecture/application/historyUseCases.js'

// Composition root: the only place that chooses concrete adapters.
const useMock = import.meta.env.VITE_USE_MOCK === 'true'
const session = createPlayerSession()
const gameService = useMock
  ? createMockGameAdapter({ games: createStorageMap(localStorage, 'chess.mock-games') })
  : createGameHttpAdapter({ token: session.token })
const playerIdentity = useMock ? createSessionPlayerAdapter(session) : createAuthenticationHttpAdapter(session)
const historyPort = useMock ? createLocalHistoryAdapter() : createHistoryHttpAdapter({ playerId: () => session.current()?.id })
const live = useMock ? createNoLiveUpdatesAdapter() : createWebSocketLiveAdapter()

const services = {
  mode: useMock ? 'mock' : 'http',
  players: createPlayerUseCases(playerIdentity),
  rooms: createRoomUseCases(useMock ? createLocalRoomAdapter(gameService) : createRoomHttpAdapter({ token: session.token }), live),
  games: createGameUseCases(gameService, historyPort, live),
  history: createHistoryUseCases(historyPort),
}

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <ServicesContext.Provider value={services}>
      <App />
    </ServicesContext.Provider>
  </StrictMode>,
)
