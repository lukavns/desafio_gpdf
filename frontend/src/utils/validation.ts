export type FieldErrors = Record<string, string>

export function required(value: string | number | null | undefined) {
  return value !== null && value !== undefined && String(value).trim() !== ''
}

export function focusFirstError(errors: FieldErrors) {
  const first = Object.keys(errors)[0]
  if (!first) return
  document.getElementById(first)?.focus()
}
