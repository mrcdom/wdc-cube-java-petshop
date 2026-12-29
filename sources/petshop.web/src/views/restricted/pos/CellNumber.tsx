// A number typed in a grid's cell: it goes when the user leaves it, or hits Enter; anything under the least goes back.
import { type Element } from "solid-js"
import Sel from "./pos-sel"

export function CellNumber(props: {
  value: number
  min: number
  step: number
  label: string
  onCommit: (value: number) => void
}): Element {
  const commit = (input: HTMLInputElement) => {
    // a number input: the browser reads it in its own language
    const value = input.valueAsNumber
    if (!Number.isFinite(value) || value < props.min) {
      input.value = String(props.value)
      return
    }
    if (value !== props.value) props.onCommit(value)
  }
  return (
    <input
      class={[Sel.input, Sel.cellInput]}
      type="number"
      inputmode="decimal"
      min={props.min}
      step={props.step}
      aria-label={props.label}
      value={props.value}
      onChange={(event) => commit(event.currentTarget)}
      onKeyDown={(event) => event.key === "Enter" && commit(event.currentTarget)}
    />
  )
}
