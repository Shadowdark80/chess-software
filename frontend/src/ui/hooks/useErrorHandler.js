import { useToast } from './toastContext.js'

/** Shows the error of a request and, if the session is no longer valid, goes back to the login. */
export function useErrorHandler(onSessionExpired) {
  const toast = useToast()
  return (error) => {
    toast(error)
    if (error.status === 401) onSessionExpired()
  }
}
