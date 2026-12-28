// The record's Medical notes tab: a new note (the rich editor, its attachments sent as they are chosen) for a
// veterinarian or a manager, and the notes, the most recent first.
import { For, Show, createEffect, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { PetNotesTabEmitter, type PetNotesTabState } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetNotesTabScope"
import { Button, Dropzone, Fieldset, Icon, RichEditor } from "@root/components/ui"
import { formatDateTime } from "@root/format"
import { t, tm } from "@root/i18n"
import Sel from "./pet-record-sel"

export type PetNotesTabEvents = Pick<
  PetNotesTabEmitter,
  "onSyncDraft" | "onAttach" | "onRemoveAttachment" | "onSave" | "onDiscard" | "onRetry"
>

/** The largest attachment, in bytes. */
export const MAX_ATTACHMENT = 5 * 1024 * 1024

/** Whether the editor holds text: its empty markup is none. */
export const hasText = (html: string | undefined) =>
  (html ?? "").replace(/<[^>]*>/g, "").replace(/&nbsp;/g, " ").trim().length > 0

export function PetNotesTabScreen(props: { scope: PetNotesTabState; send: PetNotesTabEvents }): Element {
  const s = props.scope
  const send = props.send
  const notes = () => s.notes ?? []
  const attachments = () => s.draftAttachments ?? []
  // the editor's text is the view's while the user types (it goes silently); what the presentation writes (a note
  // saved, discarded) comes back into it
  const [draft, setDraft] = createSignal(s.draft ?? "")
  createEffect(
    () => s.draft ?? "",
    (next) => {
      setDraft(next)
    },
  )
  return (
    <div class={[Sel.flexCol, Sel.gap12]}>
      <Show when={s.canWrite}>
        <Fieldset legend={t("pets.notes.newNote")}>
          <div class={[Sel.flexCol, Sel.gap12]}>
            <RichEditor
              value={draft()}
              onChange={(html) => {
                setDraft(html)
                send.onSyncDraft(html)
              }}
              placeholder={t("pets.notes.placeholder")}
              ariaLabel={t("pets.notes.aria")}
            />
            <div class={Sel.notesAttach}>
              <Dropzone
                text={s.uploading ? t("pets.sending") : t("pets.notes.drop")}
                accept="application/pdf,image/*"
                multiple
                maxBytes={MAX_ATTACHMENT}
                onFiles={(files) => send.onAttach(files)}
                disabled={s.uploading}
              />
              <ul class={Sel.attachments}>
                <For each={attachments()} fallback={<li class={Sel.textSecondary}>{t("pets.notes.attachmentsEmpty")}</li>}>
                  {(item) => (
                    <li>
                      <a href={bridge.downloadUrl(item.file) ?? "#"} target="_blank" rel="noopener">
                        {item.name}
                      </a>
                      <button
                        type="button"
                        class={Sel.iconBtn}
                        aria-label={t("pets.notes.removeAttachment", { name: item.name ?? "" })}
                        onClick={() => send.onRemoveAttachment(item.id ?? 0)}
                      >
                        <Icon name="close" size={14} />
                      </button>
                    </li>
                  )}
                </For>
              </ul>
            </div>
            <Show when={s.saveError}>
              <p class={Sel.formError} role="alert">
                {tm(s.saveError?.message)}
              </p>
            </Show>
            <div class={Sel.formActions}>
              <Button disabled={!hasText(draft()) && !attachments().length} onClick={() => send.onDiscard()}>
                {t("pets.discard")}
              </Button>
              <Button variant="primary" disabled={!hasText(draft()) || s.uploading} onClick={() => send.onSave()}>
                {t("pets.notes.save")}
              </Button>
            </div>
          </div>
        </Fieldset>
      </Show>
      <div class={[Sel.flexItemsCenter, Sel.gap8]}>
        <h2 class={Sel.cardTitle}>{t("pets.notes.title")}</h2>
        <span class={Sel.textSecondary}>{s.loading ? t("pets.loading") : t("pets.notes.count", { count: String(notes().length) })}</span>
      </div>
      <Show when={s.error}>
        <p class={Sel.formError} role="alert">
          {tm(s.error?.message)}{" "}
          <Button size="sm" onClick={() => send.onRetry()}>
            {t("pets.retry")}
          </Button>
        </p>
      </Show>
      <For each={notes()} keyed={(note: { id?: number }) => note.id}>
        {(note) => (
          <article class={[Sel.card, "note"]} data-note={note().id}>
            <header class={Sel.noteHead}>
              <strong>{formatDateTime(note().date)}</strong> · {note().vetName}
            </header>
            {/* sanitized by the server (an allow list); the editor makes only simple markup */}
            <div class={Sel.richHtml} innerHTML={note().html ?? ""} />
            <Show when={(note().attachments ?? []).length}>
              <ul class={Sel.attachments}>
                <For each={note().attachments ?? []}>
                  {(item) => (
                    <li>
                      <a href={bridge.downloadUrl(item.file) ?? "#"} target="_blank" rel="noopener">
                        📎 {item.name}
                      </a>
                    </li>
                  )}
                </For>
              </ul>
            </Show>
          </article>
        )}
      </For>
    </div>
  )
}

export function PetNotesTabView(props: ViewProps): Element {
  return <PetNotesTabScreen {...bridge.bindView(props, PetNotesTabEmitter)} />
}
