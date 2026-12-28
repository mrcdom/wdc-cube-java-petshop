/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Tab bar.
 */
import type { JSX } from '@solidjs/web';
import { Tabs as KTabs } from '@kobalte/core/tabs';
import { For, type Element } from 'solid-js';
import Sel from '@root/global-sel';

/** A tab; its value is the code it stands for (an enum's name, an id). */
export type TabItem<T extends string = string> = { value: T; label: string };

/**
 * Tab bar. Only the bar: the content of the active tab is a scope (the presenter swaps it), drawn by the owner below
 * the bar. The active tab is an address parameter, so `value` comes from the scope and the switch is requested (`onChange`).
 */
export function TabBar<T extends string = string>(props: {
  tabs: readonly TabItem<T>[];
  value: T;
  onChange: (value: T) => void;
  class?: JSX.ClassValue;
  ariaLabel?: string;
}): Element {
  // Kobalte hands back the string of the tab chosen: one of the tabs' values
  return (
    <KTabs value={props.value} onChange={(value) => value !== props.value && props.onChange(value as T)} class={[props.class]}>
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
