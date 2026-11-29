'use client'

import { useState, type ComponentProps } from 'react'
import { Modal, ModalClose, ModalTitle } from '@/components/shared/overlays/Modal'
import { cn } from '@/lib/utils'
import { resolveImageUrl } from '@/lib/utils/url'
import { Avatar } from './Avatar'

/**
 * An avatar that opens its picture larger when clicked. Without a picture there is nothing to
 * enlarge, so the initials stay as plain content.
 */
export function ZoomableAvatar(props: ComponentProps<typeof Avatar>) {
  const [open, setOpen] = useState(false)
  const { name, imageUrl, shape = 'circle' } = props

  if (!imageUrl) return <Avatar {...props} />

  return (
    <>
      <button
        type="button"
        onClick={() => setOpen(true)}
        aria-label={`Ampliar imagen de ${name}`}
        title="Ver imagen"
        className={cn(
          'block shrink-0 cursor-zoom-in outline-none transition-opacity hover:opacity-90 focus-visible:ring-[3px] focus-visible:ring-ring/50',
          shape === 'circle' ? 'rounded-full' : 'rounded-xl',
        )}
      >
        <Avatar {...props} />
      </button>

      <Modal open={open} onClose={() => setOpen(false)} className="p-4">
        <div className="mb-3 flex items-center justify-between gap-3">
          <ModalTitle className="truncate text-base font-semibold text-foreground">{name}</ModalTitle>
          <ModalClose />
        </div>
        {/* Plain <img>, as in Avatar: the picture's host varies by environment. */}
        {/* eslint-disable-next-line @next/next/no-img-element */}
        <img
          src={resolveImageUrl(imageUrl)}
          alt={`Imagen de ${name}`}
          className="mx-auto aspect-square max-h-[70dvh] w-full rounded-xl bg-logo-surface object-contain"
        />
      </Modal>
    </>
  )
}
