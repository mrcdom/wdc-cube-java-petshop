/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Date field.
 */
import type { JSX } from '@solidjs/web';
import { Show, type Element } from 'solid-js';
import Sel from '@root/global-sel';

export type DateFieldProps = {
  label?: string;
  /** ISO date (`yyyy-mm-dd`) or empty. */
  value: string;
  onChange: (date: Date | null) => void;
  max?: string;
  min?: string;
  error?: string | undefined;
  readOnly?: boolean;
  class?: JSX.ClassValue;
};

/** Date: the browser's native picker (accessible and localized), returning a `Date` at local noon. */
export function DateField(props: DateFieldProps): Element {
  return (
    <label class={[Sel.field, props.class]} data-invalid={props.error ? '' : undefined}>
      <Show when={props.label}>
        <span class={Sel.fieldLabel}>{props.label}</span>
      </Show>
      <input
        class={Sel.input}
        type="date"
        value={props.value}
        min={props.min}
        max={props.max}
        readonly={props.readOnly}
        onChange={(event) => {
          const iso = event.currentTarget.value;
          props.onChange(iso ? new Date(`${iso}T12:00:00`) : null);
        }}
      />
      <Show when={props.error}>
        <span class={Sel.fieldError}>{props.error}</span>
      </Show>
    </label>
  );
}
