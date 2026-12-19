import { useCallback, useEffect, useState } from 'react'
import Header from './components/Header.jsx'
import ToastProvider from './components/ToastProvider.jsx'
import HomePage from './pages/HomePage.jsx'
import RoomPage from './pages/RoomPage.jsx'
import GamePage from './pages/GamePage.jsx'
import HistoryPage from './pages/HistoryPage.jsx'
import ReplayPage from './pages/ReplayPage.jsx'
import WelcomePage from './pages/WelcomePage.jsx'
import { useHashRoute } from './hooks/useHashRoute.js'
import { useTheme } from './hooks/useTheme.js'
import { useServices } from './servicesContext.js'

const PAGES = { home: HomePage, room: RoomPage, game: GamePage, history: HistoryPage, replay: ReplayPage }

export default function App() {
  const { players, mode } = useServices()
  const route = useHashRoute()
  const [theme, toggleTheme] = useTheme()
  const [player, setPlayer] = useState(() => players.current())

  const leave = useCallback(() => {
    players.leave()
    setPlayer(null)
  }, [players])

  // After a reload, the remembered session may have expired.
  useEffect(() => {
    if (players.current()) players.isStillValid().then((valid) => valid || leave())
  }, [players, leave])

  const Page = player ? PAGES[route.name] : WelcomePage

  return (
    <ToastProvider>
      <div className="app">
        <Header route={route} player={player} theme={theme} onToggleTheme={toggleTheme} onLeave={leave} mode={mode} />
        <main className="main" key={`${route.name}-${route.code ?? route.gameId ?? ''}`}>
          <Page route={route} player={player} onEnter={setPlayer} onSessionExpired={leave} />
        </main>
        <footer className="footer">Proyecto de Ingeniería del Software II · ULPGC</footer>
      </div>
    </ToastProvider>
  )
}
