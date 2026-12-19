// Same rule as player-service: 3-20 letters, digits, _ or -.
const USERNAME = /^[A-Za-z0-9_-]{3,20}$/

export const USERNAME_HINT = 'El usuario debe tener de 3 a 20 caracteres: letras sin tilde, números, _ o -.'

export function isValidUsername(username) {
  return USERNAME.test(username)
}
