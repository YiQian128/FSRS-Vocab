import type { ZodError } from 'zod'

export const zodToFieldErrors = (error: ZodError): Record<string, string> => {
  const result: Record<string, string> = {}
  for (const issue of error.issues) {
    const path = issue.path.join('.')
    result[path || '_global'] = issue.message
  }
  return result
}
