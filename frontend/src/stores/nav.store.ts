import { create } from 'zustand'
import { createJSONStorage, persist } from 'zustand/middleware'
import { advanceTrail, type TrailNode } from '@/lib/navigation/trail'

interface NavState {
  trail:   TrailNode[]
  /** Entity names already loaded, by titleId. */
  titles:  Record<string, string>
  /** Whose trail this is: it never survives a change of account. */
  owner:   string | null
  /** A menu click waiting for its page: the next arrival starts a new trail. */
  restart: { from: string; to: string } | null
}

interface NavActions {
  /** Records the arrival at `href`, described by `chain`. */
  visit:     (href: string, chain: TrailNode[], owner: string | null) => void
  startOver: (to: string) => void
  setTitle:  (titleId: string, title: string) => void
}

/** The current address, with the query serialised as the tracker does it. */
function currentHref(): string {
  if (typeof window === 'undefined') return ''
  const query = new URLSearchParams(window.location.search).toString()
  return query ? `${window.location.pathname}?${query}` : window.location.pathname
}

export const useNavStore = create<NavState & NavActions>()(
  persist(
    (set) => ({
      trail:   [],
      titles:  {},
      owner:   null,
      restart: null,

      visit: (href, chain, owner) =>
        set((state) => {
          const sameOwner = state.owner === owner
          let trail   = sameOwner ? state.trail : []
          let restart = state.restart

          if (restart) {
            // Still on the page where the menu was clicked: wait for the new one.
            if (href === restart.from && href !== restart.to) return state
            trail = []
            restart = null
          }

          const next = advanceTrail(trail, chain)
          const unchanged = sameOwner && restart === state.restart && JSON.stringify(next) === JSON.stringify(state.trail)
          return unchanged ? state : { trail: next, owner, restart, titles: sameOwner ? state.titles : {} }
        }),

      startOver: (to) => set({ restart: { from: currentHref(), to } }),

      setTitle: (titleId, title) =>
        set((state) => (state.titles[titleId] === title ? state : { titles: { ...state.titles, [titleId]: title } })),
    }),
    {
      name:       'trayectoria-nav',
      // Per tab, and kept across reloads.
      storage:    createJSONStorage(() => sessionStorage),
      partialize: ({ trail, titles, owner }) => ({ trail, titles, owner }),
    },
  ),
)
