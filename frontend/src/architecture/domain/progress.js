/**
 * How far a game has gone: every move counts two and the end one more, so a resignation (no move) is still
 * newer than the position before it. Notices can arrive out of order, and the page also asks game-service
 * itself, so an older copy of the game must never replace a newer one.
 */
export const progressOf = (game) => game.moves.length * 2 + (game.status === 'FINISHED' ? 1 : 0)

export const newestGame = (current, candidate) =>
  !current || current.id !== candidate.id || progressOf(candidate) >= progressOf(current) ? candidate : current
