/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Single-option select on top of Kobalte.
 */
import type { JSX } from '@solidjs/web';
import { Select as KSelect } from '@kobalte/core/select';
import { Show, type Element } from 'solid-js';
import { Icon } from '../icon/icon';
import Sel from '@root/global-sel';

/** An option; its value is the code it stands for (an enum's name, an id). */
export type SelectOption<T extends string = string> = { value: T; label: string; disabled?: boolean };

export type SelectProps<T extends string = string> = {
  label?: string;
  options: readonly SelectOption<T>[];
  value: T | undefined;
  onChange: (value: T) => void;
  placeholder?: string;
  disabled?: boolean;
  class?: JSX.ClassValue;
  /** Accessible label, when there is no visible `label`. */
  ariaLabel?: string;
  error?: string | undefined;
};

/** Single-option select, by value (text). */
export function Select<T extends string = string>(props: SelectProps<T>): Element {
  const selected = () => props.options.find((option) => option.value === props.value) ?? null;
  let trigger: HTMLButtonElement | undefined;
  // inside a dialog, the list opens in it: a modal dialog hides from assistive technologies whatever is outside it
  // (`aria-hidden`), a list portalled to the body included (its options would be read as nothing)
  const mount = () => trigger?.closest<HTMLElement>('[role="dialog"], [role="alertdialog"]') ?? undefined;
  return (
    <KSelect<SelectOption<T>>
      class={[Sel.field, props.class]}
      options={props.options as SelectOption<T>[]}
      optionValue="value"
      optionTextValue="label"
      optionDisabled="disabled"
      value={selected()}
      onChange={(option) => option && props.onChange(option.value)}
      placeholder={props.placeholder}
      disabled={props.disabled}
      validationState={props.error ? 'invalid' : 'valid'}
      itemComponent={(itemProps) => (
        <KSelect.Item item={itemProps.item} class={Sel.selectItem}>
          <KSelect.ItemLabel>{itemProps.item.rawValue.label}</KSelect.ItemLabel>
          <KSelect.ItemIndicator>
            <Icon name="check" size={14} />
          </KSelect.ItemIndicator>
        </KSelect.Item>
      )}
    >
      <Show when={props.label}>
        <KSelect.Label class={Sel.fieldLabel}>{props.label}</KSelect.Label>
      </Show>
      <KSelect.Trigger ref={(el) => (trigger = el as HTMLButtonElement)} class={[Sel.input, Sel.selectTrigger]} aria-label={props.ariaLabel}>
        <KSelect.Value<SelectOption<T>> class={Sel.selectValue}>{(state) => state.selectedOption()?.label}</KSelect.Value>
        <KSelect.Icon class={Sel.selectIcon}>
          <Icon name="chevron-down" size={16} />
        </KSelect.Icon>
      </KSelect.Trigger>
      <KSelect.Portal mount={mount()}>
        <KSelect.Content class={Sel.popover}>
          <KSelect.Listbox class={Sel.selectListbox} />
        </KSelect.Content>
      </KSelect.Portal>
      <KSelect.ErrorMessage class={Sel.fieldError}>{props.error}</KSelect.ErrorMessage>
    </KSelect>
  );
}
