import { useState } from 'react'

/** A button that asks for confirmation inside the page instead of a browser dialog. */
export default function ConfirmButton({ label, question, confirmLabel, onConfirm, disabled }) {
  const [asking, setAsking] = useState(false)
  if (!asking) {
    return <button type="button" className="button button--ghost-danger" disabled={disabled} onClick={() => setAsking(true)}>{label}</button>
  }
  return (
    <div className="confirm" role="group" aria-label={question}>
      <span>{question}</span>
      <div className="confirm__actions">
        <button type="button" className="button button--quiet" onClick={() => setAsking(false)}>Cancelar</button>
        <button type="button" className="button button--danger" onClick={() => { setAsking(false); onConfirm() }}>{confirmLabel}</button>
      </div>
    </div>
  )
}
