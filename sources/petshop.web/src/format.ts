// What the views write the same way: money in reais in the shell's language, and the Brazilian documents with their
// punctuation (the TypeScript pet shop's domain/format.ts).
import { LANGUAGE } from "@root/i18n"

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
