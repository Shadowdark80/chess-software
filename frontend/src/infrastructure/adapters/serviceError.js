/** Error with the HTTP-like status the ports use (400, 404, 409, 422, 503...). */
export function serviceError(status, message) {
  return Object.assign(new Error(message), { status })
}
