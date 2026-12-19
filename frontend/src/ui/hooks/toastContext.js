import { createContext, useContext } from 'react'

const TITLES = {
  400: 'Faltan datos',
  401: 'Sesión caducada',
  403: 'No tienes permiso',
  404: 'No encontrado',
  409: 'Ahora no se puede',
  422: 'Movimiento no válido',
  503: 'Sin conexión',
}

export const ToastContext = createContext(() => {})

/** Returns show(error | {title, message, tone}). */
export function useToast() {
  return useContext(ToastContext)
}

export function toastFromError(error) {
  return { tone: 'error', title: TITLES[error.status] ?? 'Algo ha fallado', message: error.message }
}
