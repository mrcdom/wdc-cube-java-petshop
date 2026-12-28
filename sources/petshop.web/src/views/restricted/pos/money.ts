// An amount typed in reais: the field's mask gives 1234.56; typed by hand it may come as 1.234,56 or R$ 12,5. The same
// rule as the presentation's MoneyText.
export function centsOf(text: string | null | undefined): number | undefined {
  const clean = (text ?? "").replace(/[^\d.,]/g, "")
  if (!/\d/.test(clean)) return undefined
  const normalized = clean.includes(",") ? clean.replace(/\./g, "").replace(",", ".") : clean
  if (!/^\d*(\.\d*)?$/.test(normalized)) return undefined
  const value = Number(normalized)
  return Number.isFinite(value) ? Math.round(value * 100) : undefined
}
