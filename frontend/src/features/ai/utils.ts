import { AxiosError } from 'axios'
import { isDemoMode } from '@/config/env'

/**
 * AI calls run a language model and routinely outlast the client's default 15 s timeout;
 * giving up early would show an error while the server goes on to save the result.
 */
export const AI_TIMEOUT_MS = 90_000

/** Failures the user cannot fix (provider down or not configured, timeout, network) get their own message. */
export function aiErrorMessage(error: unknown, otherwise: string): string {
  // The demo has no AI service to be down: its "AI" runs in the browser.
  if (!isDemoMode && error instanceof AxiosError) {
    const status = error.response?.status
    if (status === undefined || status >= 500) {
      return 'El servicio de IA no está disponible en este momento. Intentá de nuevo más tarde.'
    }
  }
  return otherwise
}
