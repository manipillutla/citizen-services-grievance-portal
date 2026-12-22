export interface FieldProblem {
  field: string
  code: string
  message: string
}

/** Error returned by the API (problem+json) or raised when the server cannot be reached (status 0). */
export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly fieldErrors: FieldProblem[]
  readonly traceId?: string

  constructor(status: number, code: string, message: string, fieldErrors: FieldProblem[] = [], traceId?: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.fieldErrors = fieldErrors
    this.traceId = traceId
  }
}

interface ProblemBody {
  code?: string
  detail?: string
  title?: string
  traceId?: string
  fieldErrors?: FieldProblem[]
}

export async function errorFromResponse(response: Response): Promise<ApiError> {
  let body: ProblemBody = {}
  try {
    body = (await response.json()) as ProblemBody
  } catch {
    // The body was empty or not JSON; fall back to a generic message below.
  }
  return new ApiError(
    response.status,
    body.code ?? 'UNEXPECTED_ERROR',
    body.detail ?? body.title ?? 'Something went wrong. Please try again.',
    body.fieldErrors ?? [],
    body.traceId,
  )
}

export function networkError(): ApiError {
  return new ApiError(0, 'NETWORK_ERROR', 'Cannot reach the server. Check your connection and try again.')
}
