import { createEffect, createSignal, type Accessor } from 'solid-js';

/**
 * A text the user types into a form field (framework ADR 0126): the value the field shows, and what to do on each
 * keystroke. The value is the view's own as the user types, so the caret stays where it is, and follows the scope when
 * the presenter writes it back (a value normalized, the form loaded again, cleared after a save). The input keeps what
 * was typed and hands it to `write`, the emitter's writer of the field (`send.street`).
 *
 * ```tsx
 * const [street, inputStreet] = createTyped(() => s.street, send.street);
 * <TextField value={street()} onInput={inputStreet} />
 * ```
 *
 * @param read  the scope's value, as the field shows it (`() => formatCep(s.cep)`); none reads as empty
 * @param write where each keystroke goes; none: the view keeps it alone, and an event sends it (a password)
 */
export function createTyped(read: () => string | undefined, write?: (value: string) => void): readonly [Accessor<string>, (value: string) => void] {
  const [value, setValue] = createSignal(read() ?? '');
  createEffect(
    () => read() ?? '',
    (next) => {
      setValue(next);
    },
  );
  const input = (typed: string) => {
    setValue(typed);
    write?.(typed);
  };
  return [value, input] as const;
}
