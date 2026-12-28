/** The CSS selectors of the UI kit's graph-editor: spread into the global ones. */
import "./graph-editor.scss"

const GraphEditorSel = {
  graph: "ps-graph",
  graphCanvas: "ps-graph__canvas",
  graphMenu: "ps-graph__menu",
  graphRename: "ps-graph__rename",
  graphTools: "ps-graph__tools",
} as const

export default GraphEditorSel
