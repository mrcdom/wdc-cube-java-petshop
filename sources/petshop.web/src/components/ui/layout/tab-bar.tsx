/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Tab bar.
 */
import type { JSX } from '@solidjs/web';
import { Tabs as KTabs } from '@kobalte/core/tabs';
import { For, type Element } from 'solid-js';
import Sel from '@root/global-sel';

export type TabItem = { value: string; label: string };

/**
 * Tab bar. Only the bar: the content of the active tab is a scope (the presenter swaps it), drawn by the owner below
 * the bar. The active tab is an address parameter, so `value` comes from the scope and the switch is requested (`onChange`).
 */
export function TabBar(props: { tabs: readonly TabItem[]; value: string; onChange: (value: string) => void; class?: JSX.ClassValue; ariaLabel?: string }): Element {
  return (
    <KTabs value={props.value} onChange={(value) => value !== props.value && props.onChange(value)} class={[props.class]}>
      <KTabs.List class={Sel.tabsList} aria-label={props.ariaLabel}>
        <For each={props.tabs}>
          {(tab) => (
            <KTabs.Trigger class={Sel.tabsTrigger} value={tab.value}>
              {tab.label}
            </KTabs.Trigger>
          )}
        </For>
        <KTabs.Indicator class={Sel.tabsIndicator} />
      </KTabs.List>
    </KTabs>
  );
}
