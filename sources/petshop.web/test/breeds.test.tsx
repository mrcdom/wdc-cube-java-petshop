import { describe, expect, test } from "vitest"
import type { BreedsState } from "@root/generated/contract/presenter/restricted/breeds/BreedsScope"
import type { TaxonNode } from "@root/generated/contract/presenter/restricted/breeds/TaxonNode"
import { type BreedsEvents, BreedsScreen, findNode, nameOf, pathTo } from "@root/views/restricted/breeds/BreedsView"
import { t } from "@root/i18n"
import { click, draw, recorder } from "./support"
import GlobalSel from "@root/global-sel"
import BreedsSel from "@root/views/restricted/breeds/breeds-sel"
import { TaxonKind } from "@root/generated/contract/presenter/restricted/breeds/TaxonKind"

const TREE: TaxonNode = {
  id: "root",
  name: "",
  pets: 30,
  kind: TaxonKind.ROOT,
  children: [
    {
      id: "s:dog",
      name: "Cão",
      pets: 30,
      kind: TaxonKind.SPECIES,
      children: [
        {
          id: "g:dog:Companhia",
          name: "Companhia",
          pets: 30,
          kind: TaxonKind.GROUP,
          children: [{ id: "b:12", name: "Poodle", pets: 30, kind: TaxonKind.BREED, children: [] }],
        },
      ],
    },
  ],
}

describe("the breeds", () => {
  test("finds a node's path", () => {
    expect(pathTo(TREE, "b:12").map((node) => node.id)).toEqual(["root", "s:dog", "g:dog:Companhia", "b:12"])
    expect(findNode(TREE, "s:dog")?.name).toBe("Cão")
    expect(nameOf(TREE)).toBe(t("breeds.root"))
  })

  test("draws the tree open to the breed in focus, its figures, and sends the picks", () => {
    const state: BreedsState = {
      loading: false,
      tree: TREE,
      speciesCount: 1,
      breedCount: 1,
      petCount: 30,
      breedId: 12,
      centerId: "b:12",
      focusName: "Poodle",
      focusSpecies: "Cão",
      focusGroup: "Companhia",
      focusPets: 30,
      focusShare: 100,
      focusGroupPets: 30,
    }
    const { send, sent } = recorder<BreedsEvents>()
    const host = draw(() => <BreedsScreen scope={state} send={send} />)
    expect(host.querySelector(`.${GlobalSel.treeRowOn}`)?.textContent).toContain("Poodle")
    expect(host.querySelector(`.${BreedsSel.facts}`)?.textContent).toContain("Companhia")
    const rows = [...host.querySelectorAll<HTMLElement>(`[role=treeitem] .${GlobalSel.treeRow}`)]
    click(rows[0])
    click(rows.find((row) => row.textContent?.includes("Poodle")))
    expect(sent).toEqual([
      { event: "onFocusNode", args: ["root"] },
      { event: "onFocusBreed", args: [12] },
    ])
  })
})
