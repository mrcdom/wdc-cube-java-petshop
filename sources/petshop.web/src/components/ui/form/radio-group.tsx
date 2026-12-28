/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Option group (radio).
 */
import type { JSX } from '@solidjs/web';
import { RadioGroup as KRadioGroup } from '@kobalte/core/radio-group';
import { For, Show, type Element } from 'solid-js';
import Sel from '@root/global-sel';

export type ChoiceOption = { value: string; label: string };

/** Inline radio group. */
export function RadioGroup(props: {
  label?: string;
  options: readonly ChoiceOption[];
  value: string;
  onChange: (value: string) => void;
  disabled?: boolean;
  class?: JSX.ClassValue;
}): Element {
  return (
    <KRadioGroup class={[Sel.radio, props.class]} value={props.value} onChange={props.onChange} disabled={props.disabled}>
      <Show when={props.label}>
        <KRadioGroup.Label class={Sel.fieldLabel}>{props.label}</KRadioGroup.Label>
      </Show>
      <div class={Sel.radioItems}>
        <For each={props.options}>
          {(option) => (
            <KRadioGroup.Item value={option.value} class={Sel.radioItem}>
              <KRadioGroup.ItemInput class={Sel.radioInput} />
              <KRadioGroup.ItemControl class={Sel.radioControl}>
                <KRadioGroup.ItemIndicator class={Sel.radioDot} />
              </KRadioGroup.ItemControl>
              <KRadioGroup.ItemLabel>{option.label}</KRadioGroup.ItemLabel>
            </KRadioGroup.Item>
          )}
        </For>
      </div>
    </KRadioGroup>
  );
}
