'use client'

import type { ReactNode } from 'react'
import { AppShell } from '@/components/shared/layout/AppShell'
import { PublicNavbar } from '@/components/shared/layout/PublicNavbar'
import { useAuthStore } from '@/stores/auth.store'

// Profile pages are reached from both roles, and company profiles also without signing in
// (like the job board), so the shell follows whoever is looking.
export default function ProfilesLayout({ children }: { children: ReactNode }) {
  const role = useAuthStore((s) => s.user?.role)

  if (role) return <AppShell role={role}>{children}</AppShell>

  return (
    <div className="flex flex-1 flex-col bg-background">
      <PublicNavbar />
      <main className="mx-auto w-full max-w-5xl px-4 py-6 sm:px-6 lg:px-8 lg:py-8">{children}</main>
    </div>
  )
}
