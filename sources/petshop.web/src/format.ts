// What the views write the same way: money in reais in the shell's language, and the Brazilian documents with their
// punctuation (the TypeScript pet shop's domain/format.ts).
import { dateText } from "@root/generated/messages"
import { LANGUAGE, t } from "@root/i18n"

const number = new Intl.NumberFormat(LANGUAGE)

/** A number the language's way: "1.234". */
export function formatNumber(value: number | undefined): string {
  return number.format(value ?? 0)
}

/** A label with its count, "Dogs (1.234)"; the label alone when there is none. */
export function withCount(label: string, count: number | undefined): string {
  return count === undefined ? label : t("common.withCount", { label, qty: formatNumber(count) })
}

const money = new Intl.NumberFormat(LANGUAGE, { style: "currency", currency: "BRL" })

/** Cents as reais, the language's way: "R$ 1.234,50". */
export function formatMoney(cents: number | undefined): string {
  return money.format((cents ?? 0) / 100)
}

const digits = (text: string) => text.replace(/\D/g, "")

/** A CPF with its punctuation, when it has 11 digits. */
export function formatCpf(cpf: string | undefined): string {
  const d = digits(cpf ?? "")
  return d.length === 11 ? `${d.slice(0, 3)}.${d.slice(3, 6)}.${d.slice(6, 9)}-${d.slice(9)}` : (cpf ?? "")
}

/** A CNPJ with its punctuation, when it has its 14 characters: "11.222.333/0001-81", or alphanumeric "12.ABC.345/01DE-35". */
export function formatCnpj(cnpj: string | undefined): string {
  const d = (cnpj ?? "").toUpperCase().replace(/[^0-9A-Z]/g, "")
  return d.length === 14 ? `${d.slice(0, 2)}.${d.slice(2, 5)}.${d.slice(5, 8)}/${d.slice(8, 12)}-${d.slice(12)}` : (cnpj ?? "")
}

/** A CEP with its hyphen, when it has 8 digits. */
export function formatCep(cep: string | undefined): string {
  const d = digits(cep ?? "")
  return d.length === 8 ? `${d.slice(0, 5)}-${d.slice(5)}` : (cep ?? "")
}

/** A phone with its area code: `(11) 91234-5678` or `(11) 1234-5678`. */
export function formatPhone(phone: string | undefined): string {
  const d = digits(phone ?? "")
  if (d.length === 11) return `(${d.slice(0, 2)}) ${d.slice(2, 7)}-${d.slice(7)}`
  if (d.length === 10) return `(${d.slice(0, 2)}) ${d.slice(2, 6)}-${d.slice(6)}`
  return phone ?? ""
}

/** A day (`YYYY-MM-DD`, or the day of a `YYYY-MM-DDTHH:MM`) the language's way; empty for none. */
export function formatDate(value: string | undefined): string {
  return value ? dateText(LANGUAGE, value.slice(0, 10)) : ""
}

/** A local minute (`YYYY-MM-DDTHH:MM`, as the actions write it): its day the language's way, and the time. */
export function formatDateTime(value: string | undefined): string {
  if (!value) return ""
  const time = value.length >= 16 ? value.slice(11, 16) : ""
  return time ? `${formatDate(value)} ${time}` : formatDate(value)
}

/** An age from the birth to {@code today} (both `YYYY-MM-DD`): "3 years", "5 months", "12 days"; empty for none. */
export function formatAge(birth: string | null | undefined, today: string): string {
  if (!birth) return ""
  const [y1, m1, d1] = birth.slice(0, 10).split("-").map(Number) as [number, number, number]
  const [y2, m2, d2] = today.slice(0, 10).split("-").map(Number) as [number, number, number]
  const months = (y2 - y1) * 12 + (m2 - m1) - (d2 < d1 ? 1 : 0)
  if (months < 0) return ""
  if (months >= 12) return t("format.years", { count: String(Math.floor(months / 12)) })
  if (months >= 1) return t("format.months", { count: String(months) })
  const days = Math.round((Date.UTC(y2, m2 - 1, d2) - Date.UTC(y1, m1 - 1, d1)) / 86_400_000)
  return t("format.days", { count: String(days) })
}

const kilos = new Intl.NumberFormat(LANGUAGE, { minimumFractionDigits: 1, maximumFractionDigits: 1 })
const signedKilos = new Intl.NumberFormat(LANGUAGE, {
  minimumFractionDigits: 1,
  maximumFractionDigits: 1,
  signDisplay: "exceptZero",
})

/** Grams as kilos, the language's way: "12.4 kg"; a dash for none. */
export function formatKg(grams: number | null | undefined, signed = false): string {
  if (grams === null || grams === undefined || (!signed && !grams)) return "—"
  return t("pets.kg", { value: (signed ? signedKilos : kilos).format(grams / 1000) })
}

