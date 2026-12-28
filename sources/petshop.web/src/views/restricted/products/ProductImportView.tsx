// The import of a spreadsheet, in a dialog: the columns it takes, the file dropped or chosen, how far the import got,
// and what it did (the lines it did not take among them). Stopping it, or closing while it goes, keeps nothing of it.
import { For, Show, createEffect, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  ProductImportEmitter,
  type ProductImportState,
} from "@root/generated/contract/presenter/restricted/products/list/importing/ProductImportScope"
import type { Download } from "@root/generated/contract/br/com/wdc/framework/cube/Download"
import { Button, DialogFrame, Dropzone, Icon } from "@root/components/ui"
import { t, tm, type MessageKey } from "@root/i18n"
import PosSel from "@root/views/restricted/pos/pos-sel"
import Sel from "./products-sel"

export type ProductImportEvents = Pick<ProductImportEmitter, "onFile" | "onTemplate" | "onStop" | "onRestart" | "onClose">

/** The spreadsheet's columns: their names are the file's (not translated); the explanation is. */
const COLUMNS: readonly [string, boolean][] = [
  ["sku", false],
  ["name", true],
  ["category", true],
  ["price", true],
  ["cost", false],
  ["supplier", false],
  ["ean", false],
  ["tags", false],
]

/** The largest spreadsheet the dialog takes. */
const MAX_BYTES = 5 * 1024 * 1024

export function ProductImportScreen(props: { scope: ProductImportState; send: ProductImportEvents; save: (download: Download) => void }): Element {
  const s = props.scope
  const send = props.send
  createEffect(
    () => s.template,
    (file) => {
      if (file) props.save(file)
    },
  )
  const summary = () => {
    const parts = [t("products.import.created", { count: String(s.created ?? 0) }), t("products.import.updated", { count: String(s.updated ?? 0) })]
    if ((s.errors ?? []).length) parts.push(t("products.import.rejected", { count: String((s.errors ?? []).length) }))
    return parts.join(", ")
  }
  const status = () =>
    (s.progress ?? 0) === 0
      ? t("products.import.sending", { file: s.fileName ?? "" })
      : t("products.import.importing", { file: s.fileName ?? "", progress: String(s.progress ?? 0) })
  return (
    <DialogFrame title={t("products.import.title")} size="md" onClose={() => send.onClose()}>
      <div class={[Sel.flexCol, Sel.gap12]}>
        <Show when={s.failure}>
          <p class={Sel.formError} role="alert">
            {tm(s.failure)}
          </p>
        </Show>

        <Show when={s.phase === "CHOOSING"}>
          <p>{t("products.import.intro")}</p>
          <table class={Sel.importColumns}>
            <tbody>
              <For each={COLUMNS}>
                {([name, required]) => (
                  <tr>
                    <th>
                      <code>{name}</code>
                      {required ? " *" : ""}
                    </th>
                    <td>{t(`products.import.columns.${name}` as MessageKey)}</td>
                  </tr>
                )}
              </For>
            </tbody>
          </table>
          <Dropzone text={t("products.import.drop")} accept=".csv,text/csv" maxBytes={MAX_BYTES} onFiles={(files) => send.onFile(files[0]!)} />
          <div class={Sel.formActions}>
            <Button variant="ghost" onClick={() => send.onTemplate()}>
              {t("products.import.template")}
            </Button>
            <div class={Sel.flex1} />
            <Button onClick={() => send.onClose()}>{t("common.close")}</Button>
          </div>
        </Show>

        <Show when={s.phase === "IMPORTING"}>
          <div class={[Sel.flexCol, Sel.gap12, Sel.importProgress]} role="status" aria-live="polite">
            <strong>{status()}</strong>
            <progress class={PosSel.progress} max={100} value={s.progress ?? 0} />
            <span class={Sel.textSecondary}>{t("products.import.closeStops")}</span>
          </div>
          <div class={Sel.formActions}>
            <Button onClick={() => send.onStop()}>{t("products.import.stop")}</Button>
          </div>
        </Show>

        <Show when={s.phase === "DONE" || s.phase === "FAILED"}>
          <Show when={s.phase === "DONE"}>
            <p class={Sel.importSummary}>
              <Icon name="check" /> {s.fileName}: {summary()}.
            </p>
          </Show>
          <Show when={(s.errors ?? []).length}>
            <div class={Sel.importErrors}>
              <div class={Sel.fieldLabel}>{t("products.import.rejectedTitle")}</div>
              <ul>
                <For each={s.errors ?? []}>
                  {(error) => (
                    <li>
                      <strong>{t("products.import.line", { line: String(error.line ?? 0) })}</strong> — {error.message}
                    </li>
                  )}
                </For>
              </ul>
            </div>
          </Show>
          <div class={Sel.formActions}>
            <Button onClick={() => send.onRestart()}>{t("products.import.another")}</Button>
            <Button variant="primary" onClick={() => send.onClose()}>
              {t("common.close")}
            </Button>
          </div>
        </Show>
      </div>
    </DialogFrame>
  )
}

export function ProductImportView(props: ViewProps): Element {
  return <ProductImportScreen {...bridge.bindView(props, ProductImportEmitter)} save={(download) => bridge.saveDownload(download)} />
}
