'use client'

import Link from 'next/link'
import { ChevronDown, LogOut, UserRound } from 'lucide-react'
import { Avatar } from '@/components/shared/data/Avatar'
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu'
import { ROUTES } from '@/config/routes'
import { useLogout } from '@/features/auth/hooks/useAuth'
import { useCandidateProfile } from '@/features/candidate/hooks/useCandidate'
import { useCompanyProfile } from '@/features/company/hooks/useCompany'
import { useMenuNavigation } from '@/lib/navigation/hooks'
import { useAuthStore } from '@/stores/auth.store'
import type { UserRole } from '@/types/global.types'

interface AccountViewProps {
  name?:         string | null
  imageUrl?:     string | null
  /** 'contain' for company logos, which a crop would cut. */
  imageFit?:     'cover' | 'contain'
  profileHref:   string
  profileLabel:  string
  roleLabel:     string
}

function AccountView({ name, imageUrl, imageFit, profileHref, profileLabel, roleLabel }: AccountViewProps) {
  const email  = useAuthStore((s) => s.user?.email)
  const logout = useLogout()
  const fromMenu = useMenuNavigation()
  // The e-mail's user part stands in while the profile loads or if it has no name yet.
  const displayName = name || email?.split('@')[0] || roleLabel

  return (
    <DropdownMenu>
      <DropdownMenuTrigger
        aria-label={`Cuenta de ${displayName}`}
        className="group flex min-w-0 items-center gap-2 rounded-full py-0.5 pl-0.5 pr-2 text-left outline-none transition-colors hover:bg-hover focus-visible:ring-[3px] focus-visible:ring-ring/50 data-[state=open]:bg-hover"
      >
        <Avatar name={displayName} imageUrl={imageUrl} fit={imageFit} className="size-7 text-[11px]" />
        <span className="hidden max-w-40 truncate text-xs font-semibold text-foreground sm:block">{displayName}</span>
        <ChevronDown className="size-3.5 shrink-0 text-muted-foreground" aria-hidden="true" />
      </DropdownMenuTrigger>

      <DropdownMenuContent align="end" className="w-60">
        <div className="border-b border-border-soft px-3 py-2">
          <p className="truncate text-sm font-semibold text-foreground">{displayName}</p>
          <p className="truncate text-xs text-muted-foreground">{email}</p>
          <p className="mt-1 text-[11px] font-medium text-brand-text">{roleLabel}</p>
        </div>
        <DropdownMenuItem asChild className="mt-1">
          <Link href={profileHref} onClick={fromMenu(profileHref)}><UserRound />{profileLabel}</Link>
        </DropdownMenuItem>
        <DropdownMenuItem destructive onSelect={logout}>
          <LogOut />
          Cerrar sesión
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}

// One component per role: each profile endpoint answers only its own role.
function CandidateAccount() {
  const { data } = useCandidateProfile()
  return (
    <AccountView
      name={[data?.firstName, data?.lastName].filter(Boolean).join(' ')}
      imageUrl={data?.profileImageUrl}
      profileHref={ROUTES.profile}
      profileLabel="Mi perfil"
      roleLabel="Candidato"
    />
  )
}

function CompanyAccount() {
  const { data } = useCompanyProfile()
  return (
    <AccountView
      name={data?.companyName}
      imageUrl={data?.logoUrl}
      imageFit="contain"
      profileHref={ROUTES.companyProfile}
      profileLabel="Mi empresa"
      roleLabel="Empresa"
    />
  )
}

export function AccountMenu({ role }: { role: UserRole }) {
  return role === 'COMPANY' ? <CompanyAccount /> : <CandidateAccount />
}
