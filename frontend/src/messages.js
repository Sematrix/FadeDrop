export const maxBytes = 1024 * 1024
const encoder = new TextEncoder()
const decoder = new TextDecoder('utf-8', { fatal: true, ignoreBOM: true })

export function byteLength(text) {
  return encoder.encode(text).length
}

function encode(bytes) {
  let binary = ''
  for (let offset = 0; offset < bytes.length; offset += 8192) {
    binary += String.fromCharCode(...bytes.subarray(offset, offset + 8192))
  }
  return btoa(binary)
}

function decode(base64) {
  return Uint8Array.from(atob(base64), character => character.charCodeAt(0))
}

function encodeLinkKey(bytes) {
  return encode(bytes).replaceAll('+', '-').replaceAll('/', '_').replace(/=+$/, '')
}

function invalidLink() {
  return new MessageError(400, 'This link is incomplete or invalid. Ask the sender for the full link.')
}

const uuidV4 = /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i
const base64Url256 = /^[A-Za-z0-9_-]{43}$/

function parseFragment(fragment) {
  const [token, encodedKey, extra] = fragment.split('.', 3)
  if (!uuidV4.test(token)) throw invalidLink()
  if (encodedKey === undefined) return { token }
  if (extra !== undefined || !base64Url256.test(encodedKey)) throw invalidLink()
  const linkKey = decode(encodedKey.replaceAll('-', '+').replaceAll('_', '/'))
  if (encodeLinkKey(linkKey) !== encodedKey) throw invalidLink()
  return { token, linkKey }
}

export class MessageError extends Error {
  constructor(status, message) {
    super(message)
    this.status = status
  }
}

async function post(path, body) {
  const response = await fetch('/api/messages' + path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
    cache: 'no-store',
    credentials: 'omit',
    redirect: 'error',
  })
  if (!response.ok) {
    const errors = {
      400: 'Check your input and try again.',
      403: 'Incorrect password. Try again.',
      404: 'This message is no longer available.',
      413: 'The message exceeds the 1 MiB limit.',
    }
    throw new MessageError(response.status, errors[response.status] || 'The service is temporarily unavailable.')
  }
  return response.json()
}

async function derive(password, salt, linkKey) {
  if (!globalThis.crypto?.subtle) {
    throw new MessageError(0, 'Encrypted messages require HTTPS or localhost.')
  }
  const crypto = globalThis.crypto.subtle
  let bits = linkKey
  if (!bits) {
    const secret = await crypto.importKey('raw', encoder.encode(password), 'PBKDF2', false, ['deriveBits'])
    bits = await crypto.deriveBits({
      name: 'PBKDF2', hash: 'SHA-256', salt, iterations: 600_000,
    }, secret, 256)
  }
  const root = await crypto.importKey('raw', bits, 'HKDF', false, ['deriveKey', 'deriveBits'])
  const params = purpose => ({
    name: 'HKDF', hash: 'SHA-256', salt, info: encoder.encode('FadeDrop/v1/' + purpose),
  })
  const key = await crypto.deriveKey(params('content'), root,
    { name: 'AES-GCM', length: 256 }, false, ['encrypt', 'decrypt'])
  const proof = await crypto.deriveBits(params('proof'), root, 256)
  return { key, proof }
}

export async function createMessage(text, days, password) {
  const bytes = encoder.encode(text)
  if (!text.trim() || bytes.length > maxBytes) {
    throw new MessageError(400, 'Enter up to 1 MiB of text.')
  }
  const linkKey = password ? null : crypto.getRandomValues(new Uint8Array(32))
  const salt = crypto.getRandomValues(new Uint8Array(16))
  const iv = crypto.getRandomValues(new Uint8Array(12))
  const { key, proof } = await derive(password, salt, linkKey)
  const ciphertext = await crypto.subtle.encrypt({ name: 'AES-GCM', iv }, key, bytes)
  const proofHash = await crypto.subtle.digest('SHA-256', proof)
  const { token, expiresAt } = await post('', {
    content: encode(new Uint8Array(ciphertext)), days,
    protection: {
      salt: encode(salt), iv: encode(iv), proofHash: encode(new Uint8Array(proofHash)),
      keyInLink: Boolean(linkKey),
    },
  })
  return { fragment: linkKey ? token + '.' + encodeLinkKey(linkKey) : token, expiresAt }
}

export async function inspectMessage(fragment) {
  const { token, linkKey } = parseFragment(fragment)
  const details = await post('/inspect', { token })
  if (Boolean(details.keyInLink) !== Boolean(linkKey)) throw invalidLink()
  return { ...details, requiresPassword: !details.keyInLink }
}

export async function openMessage(fragment, details, password) {
  const { token, linkKey } = parseFragment(fragment)
  if (Boolean(details.keyInLink) !== Boolean(linkKey)) throw invalidLink()
  const { key, proof } = await derive(password, decode(details.salt), linkKey)
  const { content } = await post('/open', { token, proof: encode(new Uint8Array(proof)) }).catch(error => {
    if (linkKey && error.status === 403) throw invalidLink()
    throw error
  })
  try {
    const text = await crypto.subtle.decrypt({ name: 'AES-GCM', iv: decode(details.iv) }, key, decode(content))
    return decoder.decode(text)
  } catch {
    throw new MessageError(0, 'Unable to decrypt this message.')
  }
}

export function formatDate(value) {
  return new Intl.DateTimeFormat('en-GB', { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value))
}
