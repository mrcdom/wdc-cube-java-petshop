/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Page header.
 */
import { Show, type Element } from 'solid-js';
import Sel from '@root/global-sel';

/** Page header: title, subtitle and actions on the right. */
export function PageHeader(props: { title: string; subtitle?: string | undefined; actions?: Element; children?: Element }): Element {
  return (
    <header class={Sel.pageHeader}>
      <div class={Sel.pageHeaderText}>
        <h1 class={Sel.pageTitle}>{props.title}</h1>
        <Show when={props.subtitle}>
          <p class={Sel.pageSubtitle}>{props.subtitle}</p>
        </Show>
      </div>
      {props.children}
      <Show when={props.actions}>
        <div class={Sel.pageActions}>{props.actions}</div>
      </Show>
    </header>
  );
}
