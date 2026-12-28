/** The CSS selectors of the UI kit's form: spread into the global ones. */
import "./button.scss"
import "./field.scss"
import "./select.scss"
import "./autocomplete.scss"
import "./checkbox.scss"
import "./dropzone.scss"
import "./segmented.scss"
import "./radio-group.scss"
import "./range-slider.scss"

const FormSel = {
  autocompleteBox: "ps-autocomplete__box",
  autocompleteChosen: "ps-autocomplete__chosen",
  autocompleteClear: "ps-autocomplete__clear",
  autocompleteList: "ps-autocomplete__list",
  autocompleteNone: "ps-autocomplete__none",
  autocompleteOptionActive: "ps-autocomplete__option--active",
  autocompleteSpinner: "ps-autocomplete__spinner",
  btn: "ps-btn",
  btnDanger: "ps-btn--danger",
  btnGhost: "ps-btn--ghost",
  btnOnBrand: "ps-btn--on-brand",
  btnPrimary: "ps-btn--primary",
  btnSecondary: "ps-btn--secondary",
  btnSm: "ps-btn--sm",
  checkbox: "ps-checkbox",
  checkboxControl: "ps-checkbox__control",
  checkboxIndicator: "ps-checkbox__indicator",
  checkboxInput: "ps-checkbox__input",
  dropzone: "ps-dropzone",
  dropzoneWrap: "ps-dropzone__wrap",
  dropzoneOver: "ps-dropzone--over",
  field: "ps-field",
  fieldDescription: "ps-field__description",
  fieldError: "ps-field__error",
  fieldLabel: "ps-field__label",
  input: "ps-input",
  popover: "ps-popover",
  radio: "ps-radio",
  radioControl: "ps-radio__control",
  radioDot: "ps-radio__dot",
  radioInput: "ps-radio__input",
  radioItem: "ps-radio__item",
  radioItems: "ps-radio__items",
  range: "ps-range",
  rangeFill: "ps-range__fill",
  rangeHead: "ps-range__head",
  rangeThumb: "ps-range__thumb",
  rangeTrack: "ps-range__track",
  rangeValue: "ps-range__value",
  segmented: "ps-segmented",
  segmentedItem: "ps-segmented__item",
  segmentedItemOn: "ps-segmented__item--on",
  selectIcon: "ps-select__icon",
  selectItem: "ps-select__item",
  selectListbox: "ps-select__listbox",
  selectTrigger: "ps-select__trigger",
  selectValue: "ps-select__value",
  textarea: "ps-textarea",
} as const

export default FormSel
