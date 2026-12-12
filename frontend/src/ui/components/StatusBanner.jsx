/** Banner with the state of the game: your turn, rival's turn, win, loss or draw. */
export default function StatusBanner({ status }) {
  return (
    <div className={`status status--${status.tone}`} role="status">
      <span className="status__dot" aria-hidden="true" />
      <div>
        <strong className="status__title">{status.title}</strong>
        <span className="status__detail">{status.detail}</span>
      </div>
    </div>
  )
}
