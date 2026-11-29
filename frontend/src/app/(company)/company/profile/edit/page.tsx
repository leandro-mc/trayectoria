import { PageHeader } from '@/components/shared/layout/PageHeader'
import { CompanyProfileForm } from '@/features/company/components/CompanyProfileForm'
import { Card } from '@/components/ui/card'

export default function EditCompanyProfilePage() {
  return (
    <div>
      <PageHeader
        title="Editar perfil de empresa"
        description="Esta información aparece en todas tus ofertas de trabajo"
      />
      <Card padding="lg">
        <CompanyProfileForm />
      </Card>
    </div>
  )
}
