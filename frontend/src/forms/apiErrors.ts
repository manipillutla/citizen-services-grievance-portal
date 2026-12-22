import { ApiError } from '../api/errors'

export interface SplitError {
  /** Field name to message, for errors that belong next to one input. */
  fields: Record<string, string>
  /** A message for the whole form, when the error is not tied to a field. */
  form: string | null
}

/** Separates field-level problems from form-level ones. Codes listed in fieldCodes are shown on a specific field. */
export function splitApiError(error: unknown, fieldCodes: Record<string, string> = {}): SplitError {
  if (!(error instanceof ApiError)) {
    return { fields: {}, form: 'Something went wrong. Please try again.' }
  }
  const fields: Record<string, string> = {}
  for (const problem of error.fieldErrors) {
    fields[problem.field] ??= problem.message
  }
  const mappedField = fieldCodes[error.code]
  if (mappedField) {
    fields[mappedField] = error.message
  }
  if (Object.keys(fields).length > 0) {
    return { fields, form: null }
  }
  return { fields: {}, form: error.traceId ? `${error.message} (reference ${error.traceId})` : error.message }
}
