/** Random UUID v4; falls back to Math.random where crypto.randomUUID is unavailable (old browsers, http). */
export function randomId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID()
  }
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (character) => {
    const random = Math.floor(Math.random() * 16)
    return (character === 'x' ? random : (random & 0x3) | 0x8).toString(16)
  })
}

/**
 * Short form of an id for tables and lists. The end is used because ids are UUIDv7: their
 * beginning is a timestamp and looks alike for records created close together.
 */
export function shortId(id: string): string {
  return id.slice(-8)
}
