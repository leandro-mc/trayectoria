import Link from 'next/link'
import { ROUTES } from '@/config/routes'
import { cn } from '@/lib/utils'

/** A company's name, linking to its public profile. */
export function CompanyLink({ companyId, name, className }: { companyId: number; name: string | null; className?: string }) {
  return (
    <Link
      href={ROUTES.companyPublic(companyId)}
      className={cn('text-muted-foreground underline-offset-2 hover:text-brand-text hover:underline', className)}
    >
      {name ?? 'Empresa'}
    </Link>
  )
}
