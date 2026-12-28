/** The CSS selectors of the UI kit's rich-editor: spread into the global ones. */
import "./rich-editor.scss"

const RichEditorSel = {
  rich: "ps-rich",
  richContent: "ps-rich__content",
  richGroup: "ps-rich__group",
  richHost: "ps-rich__host",
  richHtml: "ps-rich__html",
  richSource: "ps-rich__source",
  richTool: "ps-rich__tool",
  richToolOn: "ps-rich__tool--on",
  richToolbar: "ps-rich__toolbar",
  richReadonly: "ps-rich--readonly",
} as const

export default RichEditorSel
