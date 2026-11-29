import { useState } from 'react'
import { imageFileProblem, uploadErrorMessage } from '@/lib/utils/image-upload'

interface UploadMutation {
  mutate: (file: File) => void
  reset:  () => void
  error:  unknown
}

/** Checks the chosen picture before uploading it, and says in words why it could not be saved. */
export function useImagePicker({ mutate, reset, error }: UploadMutation) {
  const [problem, setProblem] = useState<string | null>(null)

  function pick(file: File) {
    const found = imageFileProblem(file)
    setProblem(found)
    reset()
    if (!found) mutate(file)
  }

  return { pick, message: problem ?? (error ? uploadErrorMessage(error) : null) }
}
