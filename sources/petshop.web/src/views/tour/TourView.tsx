// The tour (Welcome), a dialog of the shell over the screen: each page's icon and color are the view's, its texts
// the catalog's (tour.p<n>.*).
import { For, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { TourEmitter, type TourState } from "@root/generated/contract/presenter/restricted/tour/TourScope"
import { Button, DialogFrame } from "@root/components/ui"
import { t, type MessageKey } from "@root/i18n"
import Sel from "./tour-sel"

/** Each page: its icon, its color and how many paragraphs it has (a, b). */
const PAGES = [
  { icon: "🐾", color: "#0f766e", paragraphs: 2 },
  { icon: "📅", color: "#3b6ea8", paragraphs: 1 },
  { icon: "🐶", color: "#e0a43a", paragraphs: 1 },
  { icon: "🛒", color: "#b8494a", paragraphs: 1 },
  { icon: "📊", color: "#7a5cb0", paragraphs: 2 },
  { icon: "⚙️", color: "#5f9e57", paragraphs: 2 },
] as const

export type TourEvents = Pick<TourEmitter, "onPage" | "onClose">

export function TourScreen(props: { scope: TourState; send: TourEvents }): Element {
  const s = props.scope
  const send = props.send
  const page = () => s.page ?? 1
  const count = () => s.pageCount ?? PAGES.length
  const current = () => PAGES[page() - 1] ?? PAGES[0]
  const text = (suffix: string) => t(`tour.p${page()}.${suffix}` as MessageKey)
  return (
    <DialogFrame
      title={t("tour.title")}
      onClose={() => send.onClose()}
      footer={
        <div class={Sel.nav}>
          <Button disabled={page() <= 1} onClick={() => send.onPage(page() - 1)}>
            {t("tour.previous")}
          </Button>
          <div class={Sel.dots} role="tablist" aria-label={t("tour.pages")}>
            <For each={Array.from({ length: count() }, (_, index) => index + 1)}>
              {(n) => (
                <button
                  type="button"
                  role="tab"
                  class={[Sel.dot, n === page() && Sel.dotCurrent]}
                  aria-selected={n === page() ? "true" : "false"}
                  aria-label={t("tour.page", { page: String(n) })}
                  onClick={() => send.onPage(n)}
                />
              )}
            </For>
          </div>
          {page() >= count() ? (
            <Button variant="primary" onClick={() => send.onClose()}>
              {t("tour.start")}
            </Button>
          ) : (
            <Button variant="primary" onClick={() => send.onPage(page() + 1)}>
              {t("tour.next")}
            </Button>
          )}
        </div>
      }
    >
      <article class={Sel.tourPage}>
        <span class={Sel.tourIcon} style={{ background: current().color }} aria-hidden="true">
          {current().icon}
        </span>
        <h2 class={Sel.title}>{text("title")}</h2>
        <p>{text("a")}</p>
        {current().paragraphs > 1 ? <p>{text("b")}</p> : null}
        <p class={Sel.textSecondary}>{t("tour.pageOf", { page: String(page()), count: String(count()) })}</p>
      </article>
    </DialogFrame>
  )
}

export function TourView(props: ViewProps): Element {
  return <TourScreen {...bridge.bindView(props, TourEmitter)} />
}
