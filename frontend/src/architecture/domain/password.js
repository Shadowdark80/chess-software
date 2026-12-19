// Same rule as authentication-service: 8-64 characters.
const MIN_LENGTH = 8
const MAX_LENGTH = 64

export const PASSWORD_HINT = `La contraseña debe tener entre ${MIN_LENGTH} y ${MAX_LENGTH} caracteres.`

export function isValidPassword(password) {
  return password.length >= MIN_LENGTH && password.length <= MAX_LENGTH
}
