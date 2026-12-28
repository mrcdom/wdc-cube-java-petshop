/** The CSS selectors of the UI kit's layout: spread into the global ones. */
import "./badge.scss"
import "./card.scss"
import "./fieldset.scss"
import "./page-fill.scss"
import "./page-header.scss"
import "./tab-bar.scss"
import "./toolbar.scss"
import "./dialog-frame.scss"
import "./form.scss"

const LayoutSel = {
  badge: "ps-badge",
  badgeBrand: "ps-badge--brand",
  badgeDanger: "ps-badge--danger",
  badgeInfo: "ps-badge--info",
  badgeNeutral: "ps-badge--neutral",
  badgeOk: "ps-badge--ok",
  badgeWarn: "ps-badge--warn",
  card: "ps-card",
  cardHeader: "ps-card__header",
  cardTitle: "ps-card__title",
  dialog: "ps-dialog",
  dialogBody: "ps-dialog__body",
  dialogFooter: "ps-dialog__footer",
  dialogHeader: "ps-dialog__header",
  dialogOverlay: "ps-dialog__overlay",
  dialogPositioner: "ps-dialog__positioner",
  dialogTitle: "ps-dialog__title",
  dialogLg: "ps-dialog--lg",
  dialogMd: "ps-dialog--md",
  dialogSm: "ps-dialog--sm",
  fieldset: "ps-fieldset",
  fieldsetLegend: "ps-fieldset__legend",
  formActions: "ps-form__actions",
  formError: "ps-form__error",
  formGrid: "ps-form__grid",
  formSpan10: "ps-form__span-10",
  formSpan12: "ps-form__span-12",
  formSpan2: "ps-form__span-2",
  formSpan3: "ps-form__span-3",
  formSpan4: "ps-form__span-4",
  formSpan5: "ps-form__span-5",
  formSpan6: "ps-form__span-6",
  formSpan7: "ps-form__span-7",
  formSpan8: "ps-form__span-8",
  formSpan9: "ps-form__span-9",
  pageActions: "ps-page__actions",
  pageHeader: "ps-page__header",
  pageHeaderText: "ps-page__header-text",
  pageSubtitle: "ps-page__subtitle",
  pageTitle: "ps-page__title",
  pageFill: "ps-page-fill",
  tabsIndicator: "ps-tabs__indicator",
  tabsList: "ps-tabs__list",
  tabsTrigger: "ps-tabs__trigger",
  toolbar: "ps-toolbar",
  toolbarNote: "ps-toolbar__note",
  toolbarSearch: "ps-toolbar__search",
} as const

export default LayoutSel
