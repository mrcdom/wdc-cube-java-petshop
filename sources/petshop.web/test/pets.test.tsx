import { flush } from "solid-js"
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest"
import type { PetListState } from "@root/generated/contract/presenter/restricted/pets/list/PetListScope"
import type { PetRecordState } from "@root/generated/contract/presenter/restricted/petrecord/PetRecordScope"
import type { PetSummaryTabState } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetSummaryTabScope"
import type { PetDataTabState } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetDataTabScope"
import type { PetVaccinesTabState } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetVaccinesTabScope"
import type { PetWeightTabState } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetWeightTabScope"
import type { PetPedigreeTabState } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetPedigreeTabScope"
import type { PetPhotosTabState } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetPhotosTabScope"
import type { PetNotesTabState } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetNotesTabScope"
import { type PetListEvents, PetListScreen, SEARCH_DELAY } from "@root/views/restricted/pets/PetListView"
import { type PetRecordEvents, PetRecordScreen } from "@root/views/restricted/petrecord/PetRecordView"
import { PetSummaryTabScreen } from "@root/views/restricted/petrecord/PetSummaryTabView"
import { type PetDataTabEvents, PetDataTabScreen } from "@root/views/restricted/petrecord/PetDataTabView"
import { type PetVaccinesTabEvents, PetVaccinesTabScreen, statusLabel } from "@root/views/restricted/petrecord/PetVaccinesTabView"
import { type PetWeightTabEvents, PetWeightTabScreen, weightRows } from "@root/views/restricted/petrecord/PetWeightTabView"
import { type PetPedigreeTabEvents, PetPedigreeTabScreen, roleOf } from "@root/views/restricted/petrecord/PetPedigreeTabView"
import { type PetPhotosTabEvents, PetPhotosTabScreen } from "@root/views/restricted/petrecord/PetPhotosTabView"
import { type PetNotesTabEvents, PetNotesTabScreen, hasText } from "@root/views/restricted/petrecord/PetNotesTabView"
import { ageLabel, kindLabel } from "@root/views/restricted/pets/labels"
import { formatAge, formatDate, formatKg } from "@root/format"
import { t } from "@root/i18n"
import { button, childViews, click, day, draw, field, recorder, type } from "./support"
import GlobalSel from "@root/global-sel"
import PetRecordSel from "@root/views/restricted/petrecord/pet-record-sel"
import PetsSel from "@root/views/restricted/pets/pets-sel"
import { Sex } from "@root/generated/contract/br/com/wdc/petshop/api/pet/Sex"
import { AnimalSize } from "@root/generated/contract/br/com/wdc/petshop/api/pet/AnimalSize"
import { PetLayout } from "@root/generated/contract/presenter/restricted/pets/PetLayout"
import { PetTab } from "@root/generated/contract/presenter/restricted/petrecord/PetTab"
import { VaccineStatus } from "@root/generated/contract/presenter/restricted/petrecord/tabs/VaccineStatus"
import { VaccineSummary } from "@root/generated/contract/presenter/restricted/petrecord/tabs/VaccineSummary"

const REX = {
  id: 7,
  name: "Rex",
  speciesId: "dog",
  speciesName: "Dog",
  breedName: "Labrador",
  sex: Sex.M,
  size: AnimalSize.L,
  birth: "2020-01-15",
  neutered: true,
  customerName: "Ana Souza",
  picture: { name: "pet-7.svg", type: "image/svg+xml", url: "download/1?exp=1&sig=x", inline: true },
}

describe("the pets' words", () => {
  test("an age, a kind and a weight, in the language's way", () => {
    expect(formatAge("2020-01-15", "2026-01-14")).toBe(t("format.years", { count: "5" }))
    expect(formatAge("2025-11-01", "2026-01-15")).toBe(t("format.months", { count: "2" }))
    expect(ageLabel(null)).toBe(t("pets.ageUnknown"))
    expect(kindLabel({ speciesId: "cat", speciesName: "Gato", breedName: "" })).toBe(`Gato · ${t("pets.srd")}`)
    expect(kindLabel({ speciesId: "cat", breedName: "" })).toBe(`cat · ${t("pets.srd")}`)
    expect(formatKg(12_400)).toBe(t("pets.kg", { value: "12.4" }))
    expect(formatKg(-300, true)).toBe(t("pets.kg", { value: "-0.3" }))
  })
})

describe("the pets' list", () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  const LIST: PetListState = {
    search: "",
    page: 1,
    pageSize: 25,
    view: PetLayout.CARDS,
    pets: [REX],
    total: 3600,
    canCreate: true,
    speciesCounts: [{ code: "dog", name: "Dog", count: 2100 }],
    sizeCounts: [
      { code: "S", name: "", count: 900 },
      { code: "M", name: "", count: 900 },
      { code: "L", name: "", count: 900 },
      { code: "XL", name: "", count: 900 },
    ],
  }

  test("draws the pets as cards, with their pictures, and opens one", () => {
    const { send, sent } = recorder<PetListEvents>()
    const host = draw(() => <PetListScreen scope={LIST} send={send} />)
    const card = host.querySelector(`.${PetsSel.petsCard}`) as HTMLElement
    expect((card.querySelector("img") as HTMLImageElement).getAttribute("src")).toContain("download/1")
    expect([...card.querySelectorAll("span")].map((part) => part.textContent)).toEqual([
      "Rex",
      "Dog · Labrador",
      `${t("pets.sexes.m")} · ${ageLabel("2020-01-15")}`,
      "Ana Souza",
    ])
    click(card)
    click(button(host, t("pets.list.newPet")))
    expect(sent).toEqual([
      { event: "onOpen", args: [7] },
      { event: "onNew", args: [] },
    ])
  })

  test("the size is chosen in a group of radios, each with its count", () => {
    const { send, sent } = recorder<PetListEvents>()
    const host = draw(() => <PetListScreen scope={LIST} send={send} />)
    const sizes = [...host.querySelectorAll("[role=radiogroup]")].find((group) =>
      group.textContent?.includes(t("pets.list.size")),
    ) as HTMLElement
    expect(sizes).toBeDefined()
    expect(sizes.querySelectorAll("input[type=radio]")).toHaveLength(5)
    click(sizes.querySelectorAll("input[type=radio]")[1])
    expect(sent).toEqual([{ event: "onSize", args: ["S"] }])
  })

  test("as a grid, the same pets in rows; the search waits for the typing", () => {
    const { send, sent } = recorder<PetListEvents>()
    const host = draw(() => <PetListScreen scope={{ ...LIST, view: PetLayout.GRID }} send={send} />)
    const cells = [...host.querySelectorAll(`.${GlobalSel.gridRowClick} [role=cell]`)].map((cell) => cell.textContent)
    expect(cells.slice(1)).toEqual(["Rex", "Dog · Labrador", `${t("pets.sexes.m")} · ${ageLabel("2020-01-15")}`, t("pets.sizes.l"), "Ana Souza"])
    type(host.querySelector("input[type=search]") as HTMLInputElement, "rex")
    vi.advanceTimersByTime(SEARCH_DELAY)
    expect(sent).toEqual([{ event: "onSearch", args: ["rex"] }])
  })
})

describe("the pet record", () => {
  const RECORD: PetRecordState = {
    origin: { key: "sections.pets" },
    petId: 7,
    header: { ...REX, customerId: 3 },
    canOpenCustomer: true,
    recordTab: PetTab.SUMMARY,
    tabBodyViewId: "tab",
  }

  test("heads with the pet and its owner, draws the tab on show, and goes back", () => {
    const { send, sent } = recorder<PetRecordEvents>()
    const children = childViews()
    const host = draw(() => <PetRecordScreen scope={RECORD} send={send} draw={children.draw} />)
    expect(host.querySelector("h1")?.textContent).toBe("Rex")
    expect(host.querySelector(`.${GlobalSel.pageSubtitle}`)?.textContent).toContain("Dog · Labrador")
    expect(host.querySelectorAll("[role=tab]")).toHaveLength(7)
    expect(children.drawn.map((child) => child.vsid)).toEqual(["tab"])
    click(host.querySelector(`.${PetRecordSel.back}`))
    click(button(host, "Ana Souza"))
    expect(sent).toEqual([
      { event: "onBack", args: [] },
      { event: "onOpenCustomer", args: [] },
    ])
  })

  test("a new pet has the Data tab alone", () => {
    const { send } = recorder<PetRecordEvents>()
    const host = draw(() => (
      <PetRecordScreen scope={{ origin: { key: "sections.pets" }, recordTab: PetTab.DATA }} send={send} draw={childViews().draw} />
    ))
    expect(host.querySelector("h1")?.textContent).toBe(t("pets.record.newPet"))
    expect([...host.querySelectorAll("[role=tab]")].map((tab) => tab.textContent)).toEqual([t("pets.record.tabs.data")])
  })
})

describe("the record's tabs", () => {
  test("the summary words the facts and the next dose, overdue in its tone", () => {
    const scope: PetSummaryTabState = {
      pet: { ...REX, coat: "Golden", allergies: "", weightGrams: 31_000, weightDate: "2025-12-01" },
      vaccines: VaccineSummary.NEXT,
      nextVaccine: "V10",
      nextDate: "2025-12-20",
      overdue: true,
    }
    const host = draw(() => <PetSummaryTabScreen scope={scope} />)
    const facts = [...host.querySelectorAll("dd")].map((dd) => dd.textContent)
    expect(facts).toContain(t("pets.summary.weightAt", { weight: formatKg(31_000), date: formatDate("2025-12-01") }))
    expect(facts).toContain(t("pets.summary.noAllergies"))
    expect(host.querySelector(`.${GlobalSel.textDanger}`)?.textContent).toBe(
      t("pets.summary.overdue") + t("pets.summary.nextAt", { name: "V10", date: formatDate("2025-12-20") }),
    )
  })

  test("the data tab draws the owner's picker for a new pet, sends what is typed, and registers", () => {
    const { send, sent } = recorder<PetDataTabEvents>()
    const children = childViews()
    const scope: PetDataTabState = {
      isNew: true,
      name: "",
      speciesId: "dog",
      breeds: [{ id: 4, name: "Labrador" }],
      size: "M",
      sex: "M",
      customerPickerViewId: "picker",
      customerError: { key: "pets.data.ownerRequired" },
    }
    const host = draw(() => <PetDataTabScreen scope={scope} send={send} draw={children.draw} />)
    expect(children.drawn.map((child) => child.vsid)).toEqual(["picker"])
    expect(host.textContent).toContain(t("pets.data.ownerRequired"))
    type(field(host, t("pets.data.name")), "Bolinha")
    click(button(host, t("pets.data.register")))
    expect(sent).toEqual([
      { event: "name", args: ["Bolinha"] },
      { event: "onSave", args: [] },
    ])
  })

  test("the vaccines show each dose's status, edit a row and save the card", () => {
    const { send, sent } = recorder<PetVaccinesTabEvents>()
    const scope: PetVaccinesTabState = {
      rows: [
        { key: "v1", id: 1, name: "V10", date: "2025-01-10", batch: "L1", next: "2025-06-01", status: VaccineStatus.OVERDUE },
        { key: "n1", name: "Raiva", date: "2024-12-01", batch: "", status: VaccineStatus.NO_BOOSTER },
      ],
      dirty: true,
      editing: "v1",
      editName: "V10",
      editDate: day("2025-01-10"),
      editBatch: "L1",
      editNext: undefined,
      editError: { key: "pets.vaccines.nameRequired" },
    }
    const host = draw(() => <PetVaccinesTabScreen scope={scope} send={send} />)
    expect(statusLabel(scope.rows![0]!)).toBe(
      t("pets.vaccines.statusAt", { status: t("pets.vaccines.status.overdue"), date: formatDate("2025-06-01") }),
    )
    expect(host.textContent).toContain(t("pets.vaccines.overdue", { count: "1" }))
    expect(host.querySelector(`.${PetRecordSel.vaccineEdit} [role=alert]`)?.textContent).toBe(t("pets.vaccines.nameRequired"))
    type(field(host, t("pets.vaccines.columns.batch")), "L2")
    click(button(host, t("pets.vaccines.apply")))
    click(host.querySelector(`[aria-label="${t("pets.vaccines.remove", { name: "Raiva" })}"]`))
    click(button(host, t("pets.vaccines.save")))
    expect(sent).toEqual([
      { event: "editBatch", args: ["L2"] },
      { event: "onApply", args: [] },
      { event: "onDelete", args: ["n1"] },
      { event: "onSave", args: [] },
    ])
  })

  test("the weight lists the weighings, the latest first with their change, and records a new one", () => {
    const { send, sent } = recorder<PetWeightTabEvents>()
    const points = [
      { date: "2025-01-01", grams: 30_000 },
      { date: "2025-03-01", grams: 31_200 },
    ]
    expect(weightRows(points).map((row) => [row.date, row.delta])).toEqual([
      ["2025-03-01", 1200],
      ["2025-01-01", undefined],
    ])
    const scope: PetWeightTabState = { points, newDate: day("2025-04-01"), newKg: "" }
    const host = draw(() => <PetWeightTabScreen scope={scope} send={send} />)
    expect(host.textContent).toContain(`${formatKg(31_200)} (${formatKg(1200, true)})`)
    type(field(host, t("pets.weight.kg")), "31.5")
    click(button(host, t("pets.weight.register")))
    click(host.querySelector(`[aria-label="${t("pets.weight.remove", { date: formatDate("2025-01-01") })}"]`))
    expect(sent).toEqual([
      { event: "newKg", args: ["31.5"] },
      { event: "onAdd", args: [] },
      { event: "onRemove", args: ["2025-01-01"] },
    ])
  })

  test("the pedigree words each relative's role, opens one, and an unknown one opens nothing", () => {
    const { send, sent } = recorder<PetPedigreeTabEvents>()
    expect(roleOf("father.mother")).toBe(t("pets.pedigree.roles.fatherMother"))
    expect(roleOf("father.mother.father")).toBe(t("pets.pedigree.roles.greatGrandfather"))
    const scope: PetPedigreeTabState = {
      knownCount: 1,
      tree: {
        path: "",
        petId: 7,
        name: "Rex",
        sex: "M",
        breedName: "Labrador",
        parents: [
          { path: "father", petId: 61, name: "Thor", sex: "M", breedName: "", birth: "2016-02-01", parents: [] },
          { path: "mother", sex: "F", name: "", breedName: "", parents: [] },
        ],
      },
      offspring: [{ petId: 90, name: "Pingo", sex: "M", birth: "2024-05-01" }],
    }
    const host = draw(() => <PetPedigreeTabScreen scope={scope} send={send} />)
    const nodes = [...host.querySelectorAll(`.${PetRecordSel.pedigree} .${PetRecordSel.pedNode}`)] as HTMLButtonElement[]
    expect(nodes.map((node) => node.querySelector("strong")?.textContent)).toEqual(["Rex", "Thor", t("pets.pedigree.unknown")])
    expect(nodes[2]!.disabled).toBe(true)
    click(nodes[1])
    click(host.querySelector(`.${PetRecordSel.offspring} .${PetRecordSel.pedNode}`))
    expect(sent).toEqual([
      { event: "onOpenPet", args: [61] },
      { event: "onOpenPet", args: [90] },
    ])
  })

  test("the photos mark the main one, choose another and remove one", () => {
    const { send, sent } = recorder<PetPhotosTabEvents>()
    const file = (n: number) => ({ name: `f${n}.png`, type: "image/png", url: `download/${n}?exp=1&sig=x`, inline: true })
    const scope: PetPhotosTabState = {
      photos: [
        { id: 1, name: "a.png", type: "image/png", file: file(1) },
        { id: 2, name: "b.png", type: "image/png", file: file(2) },
      ],
      mainPhotoId: 1,
      canUpload: true,
    }
    const host = draw(() => <PetPhotosTabScreen scope={scope} send={send} />)
    expect(host.querySelector(`.${PetRecordSel.galleryMain} img`)?.getAttribute("src")).toContain("download/1")
    click(button(host, t("pets.photos.principal")))
    click(host.querySelectorAll(`[aria-label="${t("pets.photos.remove")}"]`)[0])
    expect(sent).toEqual([
      { event: "onMain", args: [2] },
      { event: "onRemove", args: [1] },
    ])
    const shown = draw(() => <PetPhotosTabScreen scope={{ ...scope, canUpload: false }} send={send} />)
    expect(shown.querySelector(`.${GlobalSel.dropzone}`)).toBeNull()
  })

  test("the notes show the record's, with their attachments; only who writes gets the editor", () => {
    const { send } = recorder<PetNotesTabEvents>()
    expect(hasText("<p></p>")).toBe(false)
    expect(hasText("<p>Otite</p>")).toBe(true)
    expect(hasText("<p>&nbsp;</p><p>&#160;</p>")).toBe(false)
    expect(hasText("<p>&lt;b&gt;</p>")).toBe(true)
    const scope: PetNotesTabState = {
      canWrite: false,
      notes: [
        {
          id: 1,
          date: "2025-03-01T10:30",
          vetName: "Carla Menezes",
          html: "<p>Otite <b>leve</b></p>",
          attachments: [{ id: 9, name: "exame.pdf", type: "application/pdf", file: { name: "exame.pdf", url: "download/9" } }],
        },
      ],
    }
    const host = draw(() => <PetNotesTabScreen scope={scope} send={send} />)
    flush()
    expect(host.querySelector(`.${PetRecordSel.noteHead}`)?.textContent).toContain("Carla Menezes")
    expect(host.querySelector(`.${GlobalSel.richHtml} b`)?.textContent).toBe("leve")
    expect(host.querySelector(`.${PetRecordSel.attachments} a`)?.textContent).toContain("exame.pdf")
    expect(host.textContent).not.toContain(t("pets.notes.newNote"))
  })
})
