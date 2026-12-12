/**
 * A Map-like collection (has, get, set, values) saved as JSON under one key of a Web Storage
 * (localStorage is shared by every tab of the browser, sessionStorage belongs to one tab).
 */
export function createStorageMap(storage, key) {
  const read = () => JSON.parse(storage.getItem(key) ?? '{}')
  const write = (entries) => storage.setItem(key, JSON.stringify(entries))
  return {
    has: (id) => id in read(),
    get: (id) => read()[id],
    set: (id, value) => write({ ...read(), [id]: value }),
    values: () => Object.values(read()),
  }
}

/** Minimal in-memory Web Storage, for tests. */
export function createMemoryStorage() {
  const items = new Map()
  return {
    getItem: (key) => (items.has(key) ? items.get(key) : null),
    setItem: (key, value) => items.set(key, String(value)),
    removeItem: (key) => items.delete(key),
  }
}
