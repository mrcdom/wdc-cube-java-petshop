/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Dialog frame.
 */
import { Dialog as KDialog } from '@kobalte/core/dialog';
import { Show, type Element } from 'solid-js';
import { t } from '@root/i18n';
import { Icon } from '../icon/icon';
import Sel from '@root/global-sel';

export type DialogFrameProps = {
  title: string;
  /** Close request (Esc, click outside, "X"). Who actually closes is the presenter, clearing the slot. */
  onClose: () => void;
  size?: 'sm' | 'md' | 'lg';
  footer?: Element;
  children?: Element;
  role?: 'dialog' | 'alertdialog';
};

/**
 * Dialog frame: always open while it exists. The dialog mirrors a slot — it appears when the scope is
 * published and goes away when the slot is cleared —, so there is no open/closed state here.
 */
const SIZES = { sm: Sel.dialogSm, md: Sel.dialogMd, lg: Sel.dialogLg } as const;

export function DialogFrame(props: DialogFrameProps): Element {
  return (
    <KDialog open modal onOpenChange={(open) => !open && props.onClose()}>
      <KDialog.Portal>
        <KDialog.Overlay class={Sel.dialogOverlay} />
        <div class={Sel.dialogPositioner}>
          {/* the role always given: an absent one would take Kobalte's `dialog` away, and the dialog would have no role
              and so no name (its title) for assistive technologies */}
          <KDialog.Content class={[Sel.dialog, SIZES[props.size ?? 'md']]} role={props.role ?? 'dialog'}>
            {/* a plain block, not <header>/<footer>: inside the dialog they would be the page's banner and contentinfo */}
            <div class={Sel.dialogHeader}>
              <KDialog.Title class={Sel.dialogTitle}>{props.title}</KDialog.Title>
              <KDialog.CloseButton class={Sel.iconBtn} aria-label={t('common.close')}>
                <Icon name="close" />
              </KDialog.CloseButton>
            </div>
            <div class={Sel.dialogBody}>{props.children}</div>
            <Show when={props.footer}>
              <div class={Sel.dialogFooter}>{props.footer}</div>
            </Show>
          </KDialog.Content>
        </div>
      </KDialog.Portal>
    </KDialog>
  );
}
