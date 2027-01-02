// The texts of what one acts on or fills in (the buttons, the tabs, the options, the labels), whole at 1440 px in each
// language.
import { beforeAll, describe, expect, test } from "vitest"
import GlobalSel from "@root/global-sel"
import { draw } from "../support"
import { cropped, ready, wrapped } from "./support"
import { WITH_GRIDS } from "./screens/with-grids"

/** A field's label may be a `label`, a `span` or a `div`: its class tells it. */
const CONTROLS = `button, a, [role=tab], label, legend, summary, .${GlobalSel.fieldLabel}`

/** What reads as one piece: a button's or a tab's text broken in two lines pushes its neighbours. */
const ONE_LINE = "button, [role=tab]"

describe("the controls and the labels", () => {
  beforeAll(ready)

  test.each(Object.entries(WITH_GRIDS))("%s: each text is whole", (_name, { view }) => {
    draw(view)
    const controls = [...document.querySelectorAll(CONTROLS)]
    expect(controls.length, "what is measured").toBeGreaterThan(0)
    expect(controls.map(cropped).filter(Boolean), "the texts cut, and by how much").toEqual([])
    const oneLine = [...document.querySelectorAll(ONE_LINE)]
    expect(oneLine.map(wrapped).filter(Boolean), "the texts broken in two lines").toEqual([])
  })
})
