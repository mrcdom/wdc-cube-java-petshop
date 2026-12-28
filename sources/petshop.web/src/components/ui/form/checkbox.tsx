/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Checkbox.
 */
import type { JSX } from '@solidjs/web';
import { Checkbox as KCheckbox } from '@kobalte/core/checkbox';
import { type Element } from 'solid-js';
import { Icon } from '../icon/icon';
import Sel from '@root/global-sel';

export type CheckboxProps = {
  label: string;
  checked: boolean;
  onChange: (checked: boolean) => void;
  disabled?: boolean;
  class?: JSX.ClassValue;
};

/** Checkbox with a label. */
export function Checkbox(props: CheckboxProps): Element {
  return (
    <KCheckbox class={[Sel.checkbox, props.class]} checked={props.checked} onChange={(value) => props.onChange(value)} disabled={props.disabled}>
      <KCheckbox.Input class={Sel.checkboxInput} />
      <KCheckbox.Control class={Sel.checkboxControl}>
        <KCheckbox.Indicator class={Sel.checkboxIndicator}>
          <Icon name="check" size={14} />
        </KCheckbox.Indicator>
      </KCheckbox.Control>
      <KCheckbox.Label>{props.label}</KCheckbox.Label>
    </KCheckbox>
  );
}
