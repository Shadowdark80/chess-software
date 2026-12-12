import { resultText, winnerOf } from './notation.js'

/**
 * What the banner above the board says, for the given player colour (null for a spectator).
 * Returns {tone, title, detail}; tone is one of: mine, theirs, win, lose, draw, neutral.
 */
export function describeStatus(game, myColor) {
  if (game.result) return finishedStatus(game.result, myColor)
  if (!myColor) return { tone: 'neutral', title: `Juegan las ${game.turn === 'WHITE' ? 'blancas' : 'negras'}`, detail: 'Estás mirando la partida.' }
  return game.turn === myColor
    ? { tone: 'mine', title: 'Tu turno', detail: 'Elige una pieza y después la casilla de destino.' }
    : { tone: 'theirs', title: 'Turno del rival', detail: 'Esperando su movimiento…' }
}

function finishedStatus(result, myColor) {
  const winner = winnerOf(result)
  const tone = !winner ? 'draw' : toneFor(winner, myColor)
  const titles = { win: '¡Has ganado!', lose: 'Has perdido', draw: 'Tablas', neutral: 'Partida terminada' }
  return { tone, title: titles[tone], detail: resultText(result) }
}

function toneFor(winner, myColor) {
  if (!myColor) return 'neutral'
  return winner === myColor ? 'win' : 'lose'
}
