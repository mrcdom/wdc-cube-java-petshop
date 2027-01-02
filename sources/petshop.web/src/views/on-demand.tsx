// Views that come on demand (ADR 0010): a module's views are a script of their own, fetched the first time one of them
// is drawn and kept from then on. The bridge registers them like any other.
import { type Component, type Element, lazy, Loading } from "solid-js"
import type { ViewProps } from "@root/bridge"
import { t } from "@root/i18n"
import { Button, DialogFrame } from "@root/components/ui"
import Sel from "@root/global-sel"

/** A scope's emitter, which names it, and the view that draws it. */
export type Registration = { emitter: { readonly CLASS_ID: string }; view: Component<ViewProps> }

/** The names a module gives to views. */
type ViewName<M> = { [K in keyof M]: M[K] extends Component<ViewProps> ? K : never }[keyof M] & string

/** The views of the module `load` brings, by name; `view("PetListView")` fetches nothing until it is drawn. */
export function onDemand<M extends object>(load: () => Promise<M>): (name: ViewName<M>) => Component<ViewProps> {
  return (name) => {
    const View = lazy(async (): Promise<{ default: Component<ViewProps> }> => {
      try {
        return { default: (await load())[name] as Component<ViewProps> }
      } catch (error) {
        // the connection, or a new version of the page took the script away: a reload settles both
        console.error(`The views of "${name}" did not come`, error)
        return { default: () => <ScreenNotLoaded onReload={() => location.reload()} /> }
      }
    })
    return (props) => (
      <Loading fallback={<progress class={Sel.pageBusy} aria-label={t("connection.loadingScreen")} />}>
        <View {...props} />
      </Loading>
    )
  }
}

/** The script of a screen did not come: a dialog, as the place may be a screen's or a dialog's. */
export function ScreenNotLoaded(props: { onReload: () => void }): Element {
  return (
    <DialogFrame
      title={t("common.notice")}
      size="sm"
      role="alertdialog"
      onClose={() => props.onReload()}
      footer={
        <Button variant="primary" onClick={() => props.onReload()}>
          {t("connection.reloadPage")}
        </Button>
      }
    >
      <p class={Sel.textDanger}>{t("connection.screenNotLoaded")}</p>
    </DialogFrame>
  )
}
