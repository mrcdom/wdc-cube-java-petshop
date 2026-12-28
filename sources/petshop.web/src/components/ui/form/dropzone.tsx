/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * File drop area.
 */
import type { JSX } from '@solidjs/web';
import { createSignal, Show, type Element } from 'solid-js';
import { t } from '@root/i18n';
import { Icon } from '../icon/icon';
import Sel from '@root/global-sel';

export type DropzoneProps = {
  text: string;
  accept?: string;
  multiple?: boolean;
  disabled?: boolean;
  /** Maximum size per file, in bytes; larger ones are refused with a warning. */
  maxBytes?: number;
  onFiles: (files: File[]) => void;
  class?: JSX.ClassValue;
};

/** File drop area (or click to choose). */
export function Dropzone(props: DropzoneProps): Element {
  const [over, setOver] = createSignal(false);
  const [refused, setRefused] = createSignal('');
  let input!: HTMLInputElement;
  const take = (list: FileList | null | undefined) => {
    if (!list || props.disabled) return;
    const files = [...list];
    const big = props.maxBytes ? files.filter((file) => file.size > props.maxBytes!) : [];
    setRefused(big.length ? t('components.ui.tooBig', { files: big.map((file) => file.name).join(', ') }) : '');
    const ok = files.filter((file) => !big.includes(file));
    if (ok.length) props.onFiles(props.multiple ? ok : ok.slice(0, 1));
  };
  return (
    <div class={[Sel.dropzoneWrap, props.class]}>
      <button
        type="button"
        class={[Sel.dropzone, over() && Sel.dropzoneOver]}
        disabled={props.disabled}
        onClick={() => input.click()}
        onDragOver={(event) => {
          event.preventDefault();
          setOver(true);
        }}
        onDragLeave={() => setOver(false)}
        onDrop={(event) => {
          event.preventDefault();
          setOver(false);
          take(event.dataTransfer?.files);
        }}
      >
        <Icon name="upload" size={26} />
        <span>{props.text}</span>
      </button>
      <input
        ref={(el) => (input = el)}
        type="file"
        hidden
        tabindex="-1"
        aria-label={props.text}
        accept={props.accept}
        multiple={props.multiple}
        onChange={(event) => {
          take(event.currentTarget.files);
          event.currentTarget.value = '';
        }}
      />
      <Show when={refused()}>
        <span class={Sel.fieldError}>{refused()}</span>
      </Show>
    </div>
  );
}
