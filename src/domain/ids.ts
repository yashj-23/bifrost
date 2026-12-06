const ALPHABET = '0123456789abcdefghijklmnopqrstuvwxyz'
const ID_LENGTH = 10
// 252 = 36 * 7: bytes at or above it are dropped so every character is equally likely.
const UNBIASED_LIMIT = 252

/** A 10-character base36 id from crypto.getRandomValues. */
export function newId(): string {
  let id = ''
  while (id.length < ID_LENGTH) {
    const bytes = crypto.getRandomValues(new Uint8Array(16))
    for (const b of bytes) {
      if (b < UNBIASED_LIMIT && id.length < ID_LENGTH) id += ALPHABET[b % 36]
    }
  }
  return id
}
