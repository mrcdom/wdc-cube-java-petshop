import { describe, expect, test } from "vitest"
import { typedCents, typedNumber } from "@root/numbers"

// the cases of the presentation's TypedNumbersTest: what a view checks is what the presentation takes
describe("the numbers typed", () => {
  test("in Portuguese and Italian, the comma is the decimal and the dot groups", () => {
    for (const language of ["pt-BR", "it-IT"]) {
      expect(typedNumber("1.234,56", language)).toBe(1234.56)
      expect(typedNumber("12,5", language)).toBe(12.5)
      expect(typedNumber("1.234", language)).toBe(1234)
      expect(typedNumber("1.234.567", language)).toBe(1234567)
      expect(typedNumber("12.5", language)).toBe(12.5)
      expect(typedNumber(",5", language)).toBe(0.5)
    }
  })

  test("in English, the dot is the decimal and the comma groups", () => {
    expect(typedNumber("1,234.56", "en-US")).toBe(1234.56)
    expect(typedNumber("1.234", "en-US")).toBe(1.234)
    expect(typedNumber("1,234", "en-US")).toBe(1234)
    expect(typedNumber("12,50", "en-US")).toBe(12.5)
  })

  test("take a sign, the currency and spaces, and nothing else", () => {
    expect(typedNumber("-5", "pt-BR")).toBe(-5)
    expect(typedNumber(" R$ 12,5 ", "pt-BR")).toBe(12.5)
    expect(typedNumber("R$ 1.234,5", "pt-BR")).toBe(1234.5)
    for (const wrong of ["", " ", "-", ",", "1e3", "0x1p3", "12f", "NaN", "Infinity", "1,2,3", "1.23.4", "12.34,5,6", "1.2345,6", "abc", "--1", "9999999999999999"]) {
      expect(typedNumber(wrong, "pt-BR"), wrong).toBeUndefined()
    }
    expect(typedNumber(undefined, "pt-BR")).toBeUndefined()
  })

  test("an amount is in cents, never negative, never rounded", () => {
    expect(typedCents("1.234,56", "pt-BR")).toBe(123456)
    expect(typedCents("1.234", "pt-BR")).toBe(123400)
    expect(typedCents("R$ 12,5", "pt-BR")).toBe(1250)
    expect(typedCents("1,234.50", "en-US")).toBe(123450)
    expect(typedCents("R$ -5", "pt-BR")).toBeUndefined()
    expect(typedCents("12,555", "pt-BR")).toBeUndefined()
  })
})
