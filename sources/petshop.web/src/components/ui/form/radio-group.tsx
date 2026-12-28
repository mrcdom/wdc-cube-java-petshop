/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Option group (radio).
 */
import type { JSX } from '@solidjs/web';
import { RadioGroup as KRadioGroup } from '@kobalte/core/radio-group';
import { For, Show, type Element } from 'solid-js';
import Sel from '@root/global-sel';

/** A choice; its value is the code it stands for (an enum's name, an id). */
export type ChoiceOption<T extends string = string> = { value: T; label: string };

/** Inline radio group. */
export function RadioGroup<T extends string = string>(props: {
  label?: string;
  options: readonly ChoiceOption<T>[];
  value: T | undefined;
  onChange: (value: T) => void;
  disabled?: boolean;
  class?: JSX.ClassValue;
}): Element {
  // Kobalte hands back the string of the option chosen: one of the options' values
  return (
    <KRadioGroup class={[Sel.radio, props.class]} value={props.value} onChange={(value) => props.onChange(value as T)} disabled={props.disabled}>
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
