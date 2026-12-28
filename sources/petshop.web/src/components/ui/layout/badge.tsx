/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Short badge.
 */
import { type Element } from 'solid-js';
import Sel from '@root/global-sel';

export type Tone = 'ok' | 'warn' | 'danger' | 'info' | 'neutral' | 'brand';

/** Short badge ("Active", "Sent"). */
const TONES: Record<Tone, string> = {
  neutral: Sel.badgeNeutral,
  brand: Sel.badgeBrand,
  ok: Sel.badgeOk,
  warn: Sel.badgeWarn,
  danger: Sel.badgeDanger,
  info: Sel.badgeInfo,
};

export function Badge(props: { tone?: Tone; children?: Element }): Element {
  return <span class={[Sel.badge, TONES[props.tone ?? 'neutral']]}>{props.children}</span>;
}
