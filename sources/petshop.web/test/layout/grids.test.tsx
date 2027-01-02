// The titles of the grids' columns, whole at 1440 px in each language.
import { beforeAll, describe, expect, test } from "vitest"
import GlobalSel from "@root/global-sel"
import { draw } from "../support"
import { cropped, ready } from "./support"
import { WITH_GRIDS } from "./screens/with-grids"

describe("the grids' columns", () => {
  beforeAll(ready)

  test.each(Object.entries(WITH_GRIDS))("%s: each title is whole, and no column out of sight", (_name, { grids, view, wide }) => {
    draw(view)
    expect(document.querySelectorAll("[role=table]"), "the grids drawn").toHaveLength(grids ?? 0)
    const titles = [...document.querySelectorAll("[role=columnheader]")]
    expect(titles.map(cropped).filter(Boolean), "the titles cut, and by how much").toEqual([])
    const scrolled = [...document.querySelectorAll(`.${GlobalSel.gridScroll}`)].filter((grid) => grid.scrollWidth > grid.clientWidth)
    expect(scrolled, "the grids that scroll sideways").toHaveLength(wide ? 1 : 0)
  })

  test("every grid of the views is drawn here", () => {
    const views = import.meta.glob<string>("../../src/views/**/*.tsx", { query: "?raw", import: "default", eager: true })
    const written = Object.values(views).reduce((sum, source) => sum + source.split("<DataGrid").length - 1, 0)
    const drawn = Object.values(WITH_GRIDS).reduce((sum, { grids }) => sum + (grids ?? 0), 0)
    expect(drawn).toBe(written)
  })
})
