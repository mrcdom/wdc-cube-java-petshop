import { describe, expect, test } from "vitest"
import { type TourEvents, TourScreen } from "@root/views/tour/TourView"
import { t } from "@root/i18n"
import { button, click, draw, recorder } from "./support"
import TourSel from "@root/views/tour/tour-sel"

describe("the tour", () => {
  test("shows the page's texts, and goes on to the next", () => {
    const { send, sent } = recorder<TourEvents>()
    draw(() => <TourScreen scope={{ page: 2, pageCount: 6 }} send={send} />)
    // the dialog is drawn in the document's body (a portal)
    expect(document.querySelector(`.${TourSel.title}`)?.textContent).toBe(t("tour.p2.title"))
    expect(document.body.textContent).toContain(t("tour.pageOf", { page: "2", count: "6" }))
    click(button(document, t("tour.next")))
    click(button(document, t("tour.previous")))
    expect(sent).toEqual([
      { event: "onPage", args: [3] },
      { event: "onPage", args: [1] },
    ])
  })

  test("on the first page there is no going back", () => {
    const { send } = recorder<TourEvents>()
    draw(() => <TourScreen scope={{ page: 1, pageCount: 6 }} send={send} />)
    expect(button(document, t("tour.previous")).disabled).toBe(true)
  })

  test("on the last page, starting closes it", () => {
    const { send, sent } = recorder<TourEvents>()
    draw(() => <TourScreen scope={{ page: 6, pageCount: 6 }} send={send} />)
    click(button(document, t("tour.start")))
    expect(sent).toEqual([{ event: "onClose", args: [] }])
  })

  test("a dot goes to its page", () => {
    const { send, sent } = recorder<TourEvents>()
    draw(() => <TourScreen scope={{ page: 1, pageCount: 6 }} send={send} />)
    const dots = document.querySelectorAll(`.${TourSel.dot}`)
    expect(dots).toHaveLength(6)
    expect(dots[0]?.getAttribute("aria-selected")).toBe("true")
    click(dots[4])
    expect(sent).toEqual([{ event: "onPage", args: [5] }])
  })
})
