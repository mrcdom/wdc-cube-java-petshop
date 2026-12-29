/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Where a popup of the kit is portalled.
 */

/**
 * The dialog `element` is in, or `undefined` (the body). Inside a dialog, a popup opens in it: a modal dialog hides
 * from assistive technologies whatever is outside it (`aria-hidden`), a popup portalled to the body included.
 */
export function dialogOf(element: Element | undefined): HTMLElement | undefined {
  return element?.closest<HTMLElement>('[role="dialog"], [role="alertdialog"]') ?? undefined
}
