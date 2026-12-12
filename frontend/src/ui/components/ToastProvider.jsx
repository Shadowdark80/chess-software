import { useCallback, useState } from 'react'
import { ToastContext, toastFromError } from '../hooks/toastContext.js'

const LIFETIME_MS = 4500

/** Shows short messages in the corner; errors from the ports carry their status and backend message. */
export default function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([])

  const dismiss = useCallback((id) => setToasts((current) => current.filter((toast) => toast.id !== id)), [])

  const show = useCallback((input) => {
    const toast = { id: crypto.randomUUID(), tone: 'info', ...(input instanceof Error ? toastFromError(input) : input) }
    setToasts((current) => [...current.slice(-2), toast])
    setTimeout(() => dismiss(toast.id), LIFETIME_MS)
  }, [dismiss])

  return (
    <ToastContext.Provider value={show}>
      {children}
      <div className="toasts" role="status" aria-live="polite">
        {toasts.map((toast) => (
          <div key={toast.id} className={`toast toast--${toast.tone}`}>
            <div>
              <strong>{toast.title}</strong>
              {toast.message && <p>{toast.message}</p>}
            </div>
            <button type="button" className="icon-button" aria-label="Cerrar aviso" onClick={() => dismiss(toast.id)}>×</button>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  )
}
