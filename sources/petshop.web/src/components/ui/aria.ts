// The values of WAI-ARIA's states, as its attributes take them.

/** A true-or-false state (aria-expanded, aria-pressed, aria-selected). */
export function ariaFlag(on: boolean): "true" | "false" {
  return on ? "true" : "false"
}
