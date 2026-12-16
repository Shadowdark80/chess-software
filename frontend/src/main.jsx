import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './ui/styles/global.css'
import App from './ui/App.jsx'
import { ServicesContext } from './ui/servicesContext.js'
import { createGameHttpAdapter } from './infrastructure/adapters/http/GameHttpAdapter.js'
import { createPlayerHttpAdapter } from './infrastructure/adapters/http/PlayerHttpAdapter.js'
import { createMockGameAdapter } from './infrastructure/adapters/mock/MockGameAdapter.js'
import { createLocalRoomAdapter } from './infrastructure/adapters/local/LocalRoomAdapter.js'
import { createLocalHistoryAdapter } from './infrastructure/adapters/local/LocalHistoryAdapter.js'
import { createSessionPlayerAdapter } from './infrastructure/adapters/local/SessionPlayerAdapter.js'
import { createStorageMap } from './infrastructure/adapters/local/storageMap.js'
import { createPlayerUseCases } from './architecture/application/playerUseCases.js'
import { createRoomUseCases } from './architecture/application/roomUseCases.js'
import { createGameUseCases } from './architecture/application/gameUseCases.js'
import { createHistoryUseCases } from './architecture/application/historyUseCases.js'

// Composition root: the only place that chooses concrete adapters.
const useMock = import.meta.env.VITE_USE_MOCK === 'true'
const gameService = useMock
  ? createMockGameAdapter({ games: createStorageMap(localStorage, 'chess.mock-games') })
  : createGameHttpAdapter()
const playerIdentity = useMock ? createSessionPlayerAdapter() : createPlayerHttpAdapter()
const historyPort = createLocalHistoryAdapter()

const services = {
  mode: useMock ? 'mock' : 'http',
  players: createPlayerUseCases(playerIdentity),
  rooms: createRoomUseCases(createLocalRoomAdapter(gameService)),
  games: createGameUseCases(gameService, historyPort),
  history: createHistoryUseCases(historyPort),
}

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <ServicesContext.Provider value={services}>
      <App />
    </ServicesContext.Provider>
  </StrictMode>,
)
