import { useMutationState, type MutationKey, type MutationState } from '@tanstack/react-query'

/**
 * State of the most recent mutation with this key, read from the shared mutation cache.
 * Unlike the state returned by useMutation, it survives closing and reopening the panel that
 * started it, so a request that fails in the meantime is still reported.
 */
export function useLatestMutation<TData>(mutationKey: MutationKey) {
  const states = useMutationState({
    filters: { mutationKey, exact: true },
    select:  (mutation) => mutation.state as MutationState<TData>,
  })
  return states.at(-1)
}
