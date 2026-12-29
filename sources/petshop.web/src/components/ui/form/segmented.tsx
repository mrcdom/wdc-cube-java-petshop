/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Segmented toggle, on top of Kobalte's SegmentedControl: a radio group of native radios (one tab stop, the arrows
 * move and choose), drawn as pills.
 */
import { SegmentedControl } from '@kobalte/core/segmented-control';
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
  // Kobalte hands back the string of the option chosen: one of the options' values
  return (
    <SegmentedControl
      class={Sel.segmented}
      value={props.value}
      onChange={(value) => value !== props.value && props.onChange(value as T)}
      aria-label={props.ariaLabel}
    >
      <For each={props.options}>
        {(option) => (
          <SegmentedControl.Item value={option.value} class={Sel.segmentedItem}>
            <SegmentedControl.ItemInput class={Sel.segmentedInput} />
            <SegmentedControl.ItemLabel class={Sel.segmentedLabel}>{option.label}</SegmentedControl.ItemLabel>
          </SegmentedControl.Item>
        )}
      </For>
    </SegmentedControl>
  );
}
