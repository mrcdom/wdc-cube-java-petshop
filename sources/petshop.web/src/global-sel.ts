/**
 * The global CSS selectors: the utilities (styles/_utilities.scss), the page's own and its components
 * (styles/index.scss), and the UI kit's, each kit folder's from its own sel. A module's sel spreads them.
 *
 * ```tsx
 * <div class={[Sel.flexCol, Sel.gap12]}>
 * ```
 */
import "./styles/generated/tokens.css"
// the kit, in the order its styles always came (on a tie, the later wins), then the page's
import IconSel from "./components/ui/icon/icon-sel"
import FormSel from "./components/ui/form/form-sel"
import LazySel from "./components/ui/lazy/lazy-sel"
import ChartSel from "./components/ui/chart/chart-sel"
import GraphEditorSel from "./components/ui/graph-editor/graph-editor-sel"
import RichEditorSel from "./components/ui/rich-editor/rich-editor-sel"
import MenuSel from "./components/ui/menu/menu-sel"
import GridSel from "./components/ui/grid/grid-sel"
import LayoutSel from "./components/ui/layout/layout-sel"
import CalendarSel from "./components/ui/calendar/calendar-sel"
import "./styles/index.scss"

const GlobalSel = {
  // :: Utilities

  hidden: "hidden",
  block: "block",
  flex: "flex",
  flexCol: "flex-col",
  flexItemsCenter: "flex-items-center",
  flex1: "flex-1",
  gap8: "gap-8",
  gap12: "gap-12",
  textSecondary: "text-secondary",
  border: "border",
  rounded: "rounded",
  relative: "relative",
  textOk: "text-ok",
  textWarn: "text-warn",
  textDanger: "text-danger",
  textInfo: "text-info",
  visuallyHidden: "visually-hidden",

  // :: The page and its components

  chip: "ps-chip",
  chipRemove: "ps-chip__remove",
  chips: "ps-chips",
  kpi: "ps-kpi",
  kpis: "ps-kpis",
  linkBtn: "ps-link-btn",
  missingView: "ps-missing-view",
  notice: "ps-notice",
  page: "ps-page",
  pageBusy: "ps-page__busy",
  pageConnection: "ps-page__connection",
  pageConnectionNotice: "ps-page__connection-notice",
  pageShade: "ps-page__shade",
  pageStarting: "ps-page__starting",
  root: "ps-root",
  sectionPlaceholder: "ps-section-placeholder",
  toast: "ps-toast",
  toastClose: "ps-toast__close",
  toastList: "ps-toast__list",
  toastRegion: "ps-toast__region",
  toastText: "ps-toast__text",
  tree: "ps-tree",
  treeAll: "ps-tree__all",
  treeCount: "ps-tree__count",
  treeItem: "ps-tree__item",
  treeLabel: "ps-tree__label",
  treeList: "ps-tree__list",
  treeRow: "ps-tree__row",
  treeRowOn: "ps-tree__row--on",
  treeTwist: "ps-tree__twist",
  treePage: "ps-tree-page",
  treePageMain: "ps-tree-page__main",
  treePageSide: "ps-tree-page__side",
  treePageTree: "ps-tree-page__tree",

  // :: The UI kit

  ...IconSel,
  ...FormSel,
  ...LazySel,
  ...ChartSel,
  ...GraphEditorSel,
  ...RichEditorSel,
  ...MenuSel,
  ...GridSel,
  ...LayoutSel,
  ...CalendarSel,
} as const

/**
 * A module's sel: its own keys over the global ones (framework ADR 0122). A key the global ones already have is a type
 * error, so a module's key never hides a global one: such a key takes the module's block (`petsCard`).
 */
export function moduleSel<const M extends Record<string, string> & { readonly [K in keyof typeof GlobalSel]?: never }>(
  module: M,
): typeof GlobalSel & M {
  return { ...GlobalSel, ...module }
}

export default GlobalSel
