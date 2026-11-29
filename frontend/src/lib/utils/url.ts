import { apiUrl } from '@/config/env'

/**
 * Pictures kept in the API's database are stored as paths relative to it ("/v1/images/…"), so
 * they survive a change of domain. Cloudinary and demo-mode addresses are already complete.
 */
export function resolveImageUrl(url: string): string {
  return url.startsWith('/') ? `${apiUrl}${url}` : url
}

/**
 * Turns a user-typed website into a safe external link. Only http(s) is allowed: a stored
 * "javascript:" or "data:" value must never become a clickable href. A bare domain gets https.
 */
export function toExternalUrl(value: string | null | undefined): string | null {
  const text = value?.trim()
  if (!text) return null
  const candidate = /^[a-z][a-z0-9+.-]*:/i.test(text) ? text : `https://${text}`
  try {
    const url = new URL(candidate)
    return url.protocol === 'http:' || url.protocol === 'https:' ? url.href : null
  } catch {
    return null
  }
}

/** "https://www.example.com/" -> "example.com", for showing a link compactly. */
export function displayUrl(url: string): string {
  return url.replace(/^https?:\/\/(www\.)?/i, '').replace(/\/$/, '')
}
