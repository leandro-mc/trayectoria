'use client'

import { Columns2, Maximize2 } from 'lucide-react'
import { usePathname } from 'next/navigation'
import { Button } from '@/components/ui/button'
import { useNavStore } from '@/stores/nav.store'
import { useJobsParams } from '../hooks/useJobsParams'

/**
 * Switches the selected offer between the split screen and the whole width. Desktop only:
 * on a phone an offer always fills the screen.
 */
export function FullScreenToggle() {
  const pathname = usePathname()
  const { isFullScreen, setFullScreen } = useJobsParams()
  // Going back to the split screen makes sense only for someone who is browsing this list;
  // an offer opened from elsewhere (e.g. "Mis postulaciones") returns with the back button.
  const fromThisList = useNavStore((s) => s.trail.at(-2)?.key.startsWith(pathname) ?? false)

  if (isFullScreen && !fromThisList) return null

  const Icon = isFullScreen ? Columns2 : Maximize2

  return (
    <Button
      variant="outline"
      size="sm"
      onClick={() => setFullScreen(!isFullScreen)}
      className="hidden shrink-0 text-xs lg:inline-flex"
    >
      <Icon />
      {isFullScreen ? 'Pantalla dividida' : 'Pantalla completa'}
    </Button>
  )
}
