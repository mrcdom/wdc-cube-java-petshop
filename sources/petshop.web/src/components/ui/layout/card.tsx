/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Card.
 */
import type { JSX } from '@solidjs/web';
import { Show, type Element } from 'solid-js';
import Sel from '@root/global-sel';

/** Card with an optional title and actions in the corner. */
export function Card(props: { title?: string | undefined; actions?: Element; class?: JSX.ClassValue; children?: Element }): Element {
  return (
    <section class={[Sel.card, props.class]}>
      <Show when={props.title || props.actions}>
        <header class={Sel.cardHeader}>
          <h2 class={Sel.cardTitle}>{props.title}</h2>
          <div class={Sel.flex1} />
          {props.actions}
        </header>
      </Show>
      {props.children}
    </section>
  );
}
