// Numbers as a person types them, in the shell's language: the rule of the presentation's TypedNumbers, so what a view
// checks before sending is what the presentation takes.
import { LANGUAGE } from "@root/i18n"

/** The language's decimal and grouping separators, as Intl writes them. */
function separatorsOf(language: string): { decimal: string; group: string } {
  // a number large enough to be grouped in every language (Italian groups none of four digits)
  const parts = new Intl.NumberFormat(language).formatToParts(1234567.5)
  return {
    decimal: parts.find((part) => part.type === "decimal")?.value ?? ".",
    group: parts.find((part) => part.type === "group")?.value ?? ",",
  }
}

const DIGITS = /^\d+$/

/** The most digits a typed number has. */
const MAX_DIGITS = 15

/** Digits, maybe grouped by threes, without their separators; "" for none; undefined when not so. */
function grouped(text: string, group: string): string | undefined {
  if (text === "" || DIGITS.test(text)) return text
  const groups = text.split(group)
  if (groups[0] === "" || groups[0].length > 3 || !DIGITS.test(groups[0])) return undefined
  return groups.slice(1).every((each) => each.length === 3 && DIGITS.test(each)) ? groups.join("") : undefined
}

/** The number without its sign as Number reads it ("1234.56"); undefined when it is none. */
function unsigned(typed: string, decimal: string, group: string): string | undefined {
  const point = typed.indexOf(decimal)
  return point >= 0 ? withDecimal(typed, point, decimal, group) : withoutDecimal(typed, group)
}

/** A number with the language's decimal separator at point: only one, the part before it maybe grouped. */
function withDecimal(typed: string, point: number, decimal: string, group: string): string | undefined {
  if (typed.includes(decimal, point + 1)) return undefined
  const whole = grouped(typed.slice(0, point), group)
  const fraction = typed.slice(point + 1)
  if (whole === undefined || (fraction !== "" && !DIGITS.test(fraction)) || (whole === "" && fraction === "")) {
    return undefined
  }
  return (whole === "" ? "0" : whole) + (fraction === "" ? "" : `.${fraction}`)
}

/**
 * A number without the language's decimal separator: whole when well grouped; a single separator that groups nothing
 * is the other convention's decimal one.
 */
function withoutDecimal(typed: string, group: string): string | undefined {
  const whole = grouped(typed, group)
  if (whole !== undefined) return whole === "" ? undefined : whole
  const other = typed.indexOf(group)
  if (other < 0 || typed.includes(group, other + 1)) return undefined
  const before = typed.slice(0, other)
  const after = typed.slice(other + 1)
  if ((before === "" || DIGITS.test(before)) && DIGITS.test(after)) return `${before === "" ? "0" : before}.${after}`
  return undefined
}

/**
 * The number typed in the language's way: with its decimal separator, the part before it may be grouped by threes;
 * without it, a well grouped number is whole and a single separator that groups nothing is the decimal one; a sign,
 * "R$" and spaces are taken, nothing else (no exponent, no NaN). Undefined when it is none.
 */
export function typedNumber(text: string | null | undefined, language: string = LANGUAGE): number | undefined {
  let typed = (text ?? "")
    .trim()
    .replace(/^r\$/i, "")
    .replace(/[\s  ]/g, "")
  const negative = typed.startsWith("-")
  if (negative || typed.startsWith("+")) typed = typed.slice(1)
  const { decimal, group } = separatorsOf(language)
  const digits = unsigned(typed, decimal, group)
  if (digits === undefined || digits.replace(".", "").length > MAX_DIGITS) return undefined
  const value = Number(digits)
  return negative ? -value : value
}

/** The cents of an amount in reais typed; undefined when none, negative, or with more than two decimals. */
export function typedCents(text: string | null | undefined, language: string = LANGUAGE): number | undefined {
  const value = typedNumber(text, language)
  if (value === undefined || value < 0) return undefined
  const cents = Math.round(value * 100)
  return Math.abs(cents - value * 100) < 1e-6 ? cents : undefined
}
