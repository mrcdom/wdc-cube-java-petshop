/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Field group with a legend.
 */
import type { JSX } from '@solidjs/web';
import { type Element } from 'solid-js';
import Sel from '@root/global-sel';

/** Field group with a legend. */
export function Fieldset(props: { legend: string; class?: JSX.ClassValue; children?: Element }): Element {
  return (
    <fieldset class={[Sel.fieldset, props.class]}>
      <legend class={Sel.fieldsetLegend}>{props.legend}</legend>
      {props.children}
    </fieldset>
  );
}
