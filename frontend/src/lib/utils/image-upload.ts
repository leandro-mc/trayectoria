import { AxiosError } from 'axios'

// The same limits the API enforces; checking here answers at once, without sending the file.
export const IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/gif', 'image/webp']
export const MAX_IMAGE_BYTES = 5 * 1024 * 1024

/** Uploads may take longer than ordinary requests: a slow connection, or the image service. */
export const UPLOAD_TIMEOUT_MS = 60_000

const NOT_AN_IMAGE = 'Elegí una imagen JPG, PNG, GIF o WebP.'
const TOO_LARGE = 'La imagen supera los 5 MB. Elegí una más liviana.'

export function imageFileProblem(file: File): string | null {
  if (!IMAGE_TYPES.includes(file.type)) return NOT_AN_IMAGE
  if (file.size > MAX_IMAGE_BYTES) return TOO_LARGE
  return null
}

export function uploadErrorMessage(error: unknown): string {
  const status = error instanceof AxiosError ? error.response?.status : undefined
  if (status === 413) return TOO_LARGE
  if (status === 400 || status === 415) return `No se pudo leer el archivo. ${NOT_AN_IMAGE}`
  return 'No se pudo guardar la imagen. Intentá de nuevo en un momento.'
}
