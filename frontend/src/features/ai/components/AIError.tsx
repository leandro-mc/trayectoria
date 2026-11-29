import { AlertCircle, RefreshCw } from 'lucide-react'
import { Button } from '@/components/ui/button'

/** Full-panel failure state of an AI screen, with a way to try again. */
export function AIError({ message, onRetry }: { message: string; onRetry: () => void }) {
  return (
    <div role="alert" className="flex h-full flex-col items-center justify-center gap-3 p-6 text-center">
      <AlertCircle className="size-8 text-danger-text" aria-hidden="true" />
      <p className="max-w-sm text-sm text-muted-foreground">{message}</p>
      <Button onClick={onRetry}>
        <RefreshCw />
        Reintentar
      </Button>
    </div>
  )
}
