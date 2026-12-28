// The catalog's texts as the screens write them, in the test's language.
import { type Language, type MessageArg, type MessageKey, languageOf, loadLanguage, text } from "../../src/generated/messages"

export type { MessageKey }

export class Texts {
  readonly language: Language

  private constructor(locale: string) {
    this.language = languageOf(locale)
  }

  /** The texts of `locale`, loaded. */
  static async of(locale: string): Promise<Texts> {
    const texts = new Texts(locale)
    await loadLanguage(texts.language)
    return texts
  }

  /** The key's text (bound: `const { t } = texts`). */
  readonly t = (key: MessageKey, args?: Record<string, MessageArg>): string => text(this.language, key, args)

  /**
   * The names that start as the key's text does, its last value left empty (`Sale #{id}` → /^Sale #/): a dialog's
   * title, a row's control, whatever the data completes.
   */
  readonly startingWith = (key: MessageKey, args?: Record<string, MessageArg>): RegExp => {
    const literal = this.t(key, args).replace(/[.*+?^${}()|[\]\\]/g, "\\$&")
    return new RegExp("^" + literal)
  }

  /** A number, as the screens write it. */
  number(value: number): string {
    return new Intl.NumberFormat(this.language).format(value)
  }

  /** A count message (`{count, plural, …}` with the number written as `{qty}` or `{total}`), as the lists write them. */
  count(key: MessageKey, count: number): string {
    const written = this.number(count)
    return this.t(key, { count: String(count), qty: written, total: written })
  }

  /** The number written in the language back to a number (`2,812` / `2.812` → 2812). */
  parseNumber(written: string): number {
    const digits = written.replace(/[^\d]/g, "")
    if (!digits) throw new Error(`No number in “${written}”`)
    return Number(digits)
  }
}
