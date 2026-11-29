// The navigation trail behind the breadcrumb and the back button. Pure functions, no React.
//
// The trail is the way the user came, not a fixed site map: back always returns to the
// previous view, and picking a section in the menu starts a new trail.

import { NAV_ITEMS } from '@/config/navigation'
import { ROUTES } from '@/config/routes'
import type { UserRole } from '@/types/global.types'

export interface TrailNode {
  /** Identity of the view: arriving at a key already in the trail goes back to it. */
  key:      string
  /** Exact address to return to, filters and selection included. */
  href:     string
  /** Name shown until (or unless) the entity's own name is known. */
  label:    string
  /** Entity whose name replaces the label once loaded, e.g. "offer:3". */
  titleId?: string
  /** Menu entry this view is, used to highlight the sidebar. */
  section?: string
  /** Views that take each other's place, such as picking another item from the same list. */
  slot?:    string
  /** The view this one was opened on top of, within the same page. */
  closesTo?: string
}

const MAX_LENGTH = 10

/** Query parameters that pick a sub-view; the rest (filters, page) are state of the list. */
const SELECTION = ['id', 'mode', 'app', 'view']

function withQuery(path: string, params: URLSearchParams): string {
  const query = params.toString()
  return query ? `${path}?${query}` : path
}

function sectionNode(path: string, role: UserRole | null, href: string): TrailNode {
  const fromMenu = role && NAV_ITEMS[role].find((item) => item.href === path)?.label
  const label = fromMenu || (path === ROUTES.jobs ? 'Ofertas' : 'Inicio')
  return { key: path, href, label, section: path }
}

/**
 * The views that make up the current address, outermost first. The last one is where the
 * user is; the ones before it are used only when there is no trail yet (a reload or a link).
 */
export function describeLocation(pathname: string, search: URLSearchParams, role: UserRole | null): TrailNode[] {
  const state = new URLSearchParams(search)
  SELECTION.forEach((name) => state.delete(name))
  const full = withQuery(pathname, search)
  const listHref = withQuery(pathname, state)
  const selected = (updates: Record<string, string>) => {
    const params = new URLSearchParams(state)
    Object.entries(updates).forEach(([name, value]) => params.set(name, value))
    return withQuery(pathname, params)
  }
  const section = (path: string, href = path) => sectionNode(path, role, href)
  const id = search.get('id')

  //  Job board and saved offers: list > offer > AI panel
  if (pathname === ROUTES.jobs || pathname === ROUTES.saved) {
    const chain: TrailNode[] = [section(pathname, listHref)]
    if (id) {
      const offerKey = `${pathname}:offer:${id}`
      const isFullScreen = search.get('view') === 'full'
      const offer: TrailNode = isFullScreen
        ? {
          key: `${offerKey}:full`, href: selected({ id, view: 'full' }), label: 'Oferta', titleId: `offer:${id}`,
          closesTo: offerKey,
        }
        : {
          key: offerKey, href: selected({ id }), label: 'Oferta', titleId: `offer:${id}`,
          slot: `${pathname}:offer`, closesTo: pathname,
        }
      chain.push(offer)
      const mode = search.get('mode')
      if (mode === 'cv' || mode === 'interview') {
        chain.push({
          key: `${offer.key}:${mode}`, href: full, closesTo: offer.key,
          label: mode === 'cv' ? 'CV personalizado' : 'Entrevista IA',
        })
      }
    }
    return chain
  }

  //  AI lists: list > item
  if (pathname === ROUTES.curricula || pathname === ROUTES.interviews) {
    const kind = pathname === ROUTES.curricula ? 'curriculum' : 'interview'
    const chain: TrailNode[] = [section(pathname)]
    if (id) {
      chain.push({
        key: `${kind}:${id}`, href: full, titleId: `${kind}:${id}`,
        label: kind === 'curriculum' ? 'Currículum' : 'Entrevista',
        slot: kind, closesTo: pathname,
      })
    }
    return chain
  }

  //  A company's own offers: list > offer > edit | applicants > applicant
  const own = pathname.match(/^\/company\/offers\/(\d+)(?:\/(edit|applications))?$/)
  if (own) {
    const [, offerId, sub] = own
    const offerKey = `own-offer:${offerId}`
    const chain: TrailNode[] = [
      section(ROUTES.offers),
      { key: offerKey, href: ROUTES.offerDetail(Number(offerId)), label: 'Oferta', titleId: `offer:${offerId}` },
    ]
    if (sub === 'edit') chain.push({ key: `${offerKey}:edit`, href: full, label: 'Editar' })
    if (sub === 'applications') {
      const listKey = `${offerKey}:applications`
      chain.push({ key: listKey, href: listHref, label: 'Postulantes' })
      const applicant = search.get('app')
      if (applicant) {
        chain.push({
          key: `${listKey}:${applicant}`, href: full, label: 'Postulante', titleId: `application:${applicant}`,
          slot: `${listKey}:applicant`, closesTo: listKey,
        })
      }
    }
    return chain
  }

  //  Own profile: view > edit
  if (pathname === ROUTES.editProfile || pathname === ROUTES.editCompanyProfile) {
    const view = pathname === ROUTES.editProfile ? ROUTES.profile : ROUTES.companyProfile
    return [section(view), { key: pathname, href: full, label: 'Editar' }]
  }

  //  Public profiles
  const profile = pathname.match(/^\/(companies|candidates)\/(\d+)$/)
  if (profile) {
    const [, kind, profileId] = profile
    const parent =
      kind === 'candidates' ? ROUTES.offers
        : role === 'COMPANY' ? ROUTES.companyDashboard
        : role === 'CANDIDATE' ? ROUTES.dashboard
        : ROUTES.jobs
    return [
      section(parent),
      kind === 'companies'
        ? { key: `company:${profileId}`, href: full, titleId: `company:${profileId}`, label: 'Empresa' }
        // Reached from the applicant, whose step already shows the name.
        : { key: `candidate:${profileId}`, href: full, label: 'Perfil completo' },
    ]
  }

  //  Every other menu section
  if (role && NAV_ITEMS[role].some((item) => item.href === pathname)) return [section(pathname, listHref)]

  return []
}

/**
 * Puts `node` on top of `base`. Right after another view of the same entity (an offer expanded
 * from the split screen) its name would appear twice, so the step says what changed instead.
 */
function stack(base: readonly TrailNode[], node: TrailNode): TrailNode[] {
  const repeats = node.titleId !== undefined && base.at(-1)?.titleId === node.titleId
  return [...base, repeats ? { ...node, titleId: undefined, label: 'Pantalla completa' } : node]
}

/** The trail after arriving at the location described by `chain`. */
export function advanceTrail(trail: readonly TrailNode[], chain: readonly TrailNode[]): TrailNode[] {
  const target = chain.at(-1)
  if (!target) return []
  if (trail.length === 0) return [...chain]

  // Already visited: this is going back (or changing filters of the current view).
  const at = trail.findIndex((node) => node.key === target.key)
  if (at >= 0) return stack(trail.slice(0, at), target)

  const top = trail[trail.length - 1]!
  // A sibling replaces the open one; so does the view the open one was on top of.
  if ((top.slot && top.slot === target.slot) || top.closesTo === target.key) {
    return stack(trail.slice(0, -1), target)
  }

  const next = stack(trail, target)
  // Very long walks keep the starting point and the most recent steps.
  return next.length > MAX_LENGTH ? [next[0]!, ...next.slice(1 - MAX_LENGTH)] : next
}
