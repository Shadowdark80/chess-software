import { createContext, useContext } from 'react'

/** Use cases chosen in main.jsx. Components only reach the outside world through them. */
export const ServicesContext = createContext(null)

export function useServices() {
  return useContext(ServicesContext)
}
