/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Action menu (button that opens a list).
 */
import type { JSX } from '@solidjs/web';
import { DropdownMenu } from '@kobalte/core/dropdown-menu';
import { For, type Element } from 'solid-js';
import Sel from '@root/global-sel';

export type MenuAction = { label: string; onSelect: () => void; danger?: boolean; disabled?: boolean };

/** Menu button ("Actions ▾") with the actions. */
export function MenuButton(props: { label: string; actions: readonly MenuAction[]; ariaLabel?: string; class?: JSX.ClassValue }): Element {
  let trigger: HTMLButtonElement | undefined;
  // inside a dialog, the menu opens in it: a modal dialog hides from assistive technologies whatever is outside it
  const mount = () => trigger?.closest<HTMLElement>('[role="dialog"], [role="alertdialog"]') ?? undefined;
  return (
    // not modal: a modal menu hides the page from assistive technologies (`aria-hidden` on the root) while its buttons
    // stay focusable (axe aria-hidden-focus); the menu still takes the focus, the arrows and Escape
    <DropdownMenu gutter={4} placement="bottom-end" modal={false}>
      <DropdownMenu.Trigger
        ref={(el) => (trigger = el as HTMLButtonElement)}
        class={[Sel.btn, Sel.btnSecondary, Sel.btnSm, props.class]}
        aria-label={props.ariaLabel}
      >
        {props.label} <span aria-hidden="true">▾</span>
      </DropdownMenu.Trigger>
      <DropdownMenu.Portal mount={mount()}>
        <DropdownMenu.Content class={[Sel.popover, Sel.menu]}>
          <For each={props.actions}>
            {(action) => (
              <DropdownMenu.Item class={[Sel.menuItem, action.danger && Sel.menuItemDanger]} disabled={action.disabled} onSelect={action.onSelect}>
                {action.label}
              </DropdownMenu.Item>
            )}
          </For>
        </DropdownMenu.Content>
      </DropdownMenu.Portal>
    </DropdownMenu>
  );
}
