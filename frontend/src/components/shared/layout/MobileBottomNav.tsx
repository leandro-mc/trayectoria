'use client'

import { useState } from 'react'
import Link from 'next/link'
import { usePathname } from 'next/navigation'
import { MoreHorizontal } from 'lucide-react'
import { Modal, ModalClose, ModalTitle } from '@/components/shared/overlays/Modal'
import { NAV_ITEMS, getActiveHref, type NavItem } from '@/config/navigation'
import { useActiveSection, useMenuNavigation } from '@/lib/navigation/hooks'
import { cn } from '@/lib/utils'
import { useAuthStore } from '@/stores/auth.store'

const TAB = 'flex h-full flex-1 flex-col items-center justify-center gap-0.5 text-[10px] font-medium transition-colors'

/** The destinations that do not fit in the bottom bar. */
function MoreSheet({ items, onClose }: { items: readonly NavItem[]; onClose: () => void }) {
  const fromMenu = useMenuNavigation()

  return (
    <Modal open onClose={onClose} variant="bottom">
      <div aria-hidden="true" className="mx-auto mt-3 h-1 w-10 rounded-full bg-border" />
      <ModalClose className="absolute right-4 top-3" />

      <div className="border-b border-border-soft px-5 py-4">
        <ModalTitle className="font-sans text-sm font-semibold text-foreground">Más opciones</ModalTitle>
      </div>

      <nav aria-label="Más opciones" className="space-y-1 px-3 py-3">
        {items.map(({ href, icon: Icon, label }) => (
          <Link
            key={href}
            href={href}
            onClick={(event) => { fromMenu(href)(event); onClose() }}
            className="flex items-center gap-3 rounded-xl px-3 py-3 text-sm font-medium text-foreground transition-colors hover:bg-hover"
          >
            <span className="flex size-9 shrink-0 items-center justify-center rounded-xl bg-muted">
              <Icon className="size-4 text-body" aria-hidden="true" />
            </span>
            {label}
          </Link>
        ))}
      </nav>
    </Modal>
  )
}

export function MobileBottomNav() {
  const [sheetOpen, setSheetOpen] = useState(false)
  const pathname = usePathname()
  const role     = useAuthStore((s) => s.user?.role)

  const all        = NAV_ITEMS[role === 'COMPANY' ? 'COMPANY' : 'CANDIDATE']
  const items      = all.filter((i) => i.mobile)
  const section    = useActiveSection()
  const fromMenu   = useMenuNavigation()
  const activeHref = getActiveHref(section ?? pathname, items, { mobile: true })

  return (
    <>
      <nav aria-label="Principal" className="chrome shrink-0 border-t border-border bg-card pb-safe lg:hidden">
        <div className="flex h-16 items-center">
          {items.map(({ href, icon: Icon, mobile }) => {
            const isActive = href === activeHref
            return (
              <Link
                key={href}
                href={href}
                onClick={fromMenu(href)}
                aria-current={isActive ? 'page' : undefined}
                className={cn(TAB, isActive ? 'text-brand-text' : 'text-body hover:text-foreground')}
              >
                <Icon className="size-5" aria-hidden="true" />
                {mobile?.label}
              </Link>
            )
          })}

          <button
            onClick={() => setSheetOpen(true)}
            className={cn(TAB, 'text-body hover:text-foreground')}
          >
            <MoreHorizontal className="size-5" aria-hidden="true" />
            Más
          </button>
        </div>
      </nav>

      {sheetOpen && <MoreSheet items={all.filter((i) => !i.mobile)} onClose={() => setSheetOpen(false)} />}
    </>
  )
}
