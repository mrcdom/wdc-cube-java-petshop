/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Segmented toggle.
 */
import { For, type Element } from 'solid-js';
import { type ChoiceOption } from './radio-group';
import Sel from '@root/global-sel';

/** Segmented toggle (Cards | Grid). */
export function Segmented<T extends string = string>(props: {
  options: readonly ChoiceOption<T>[];
  value: T;
  onChange: (value: T) => void;
  ariaLabel?: string;
}): Element {
  return (
    <div class={Sel.segmented} role="radiogroup" aria-label={props.ariaLabel}>
      <For each={props.options}>
        {(option) => (
          <button
            type="button"
            role="radio"
            aria-checked={option.value === props.value ? 'true' : 'false'}
            class={[Sel.segmentedItem, option.value === props.value && Sel.segmentedItemOn]}
            onClick={() => option.value !== props.value && props.onChange(option.value)}
          >
            {option.label}
          </button>
        )}
      </For>
    </div>
  );
}
