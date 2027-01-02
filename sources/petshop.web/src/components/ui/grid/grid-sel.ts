/** The CSS selectors of the UI kit's grid: spread into the global ones. */
import "./data-grid.scss"
import "./pagination.scss"

const GridSel = {
  grid: "ps-grid",
  gridCell: "ps-grid__cell",
  gridCellCenter: "ps-grid__cell--center",
  gridCellRight: "ps-grid__cell--right",
  gridEmpty: "ps-grid__empty",
  gridError: "ps-grid__error",
  gridFooter: "ps-grid__footer",
  gridHead: "ps-grid__head",
  gridProgress: "ps-grid__progress",
  gridRow: "ps-grid__row",
  gridRowClick: "ps-grid__row--click",
  gridScroll: "ps-grid__scroll",
  gridLines: "ps-grid__lines",
  gridLine: "ps-grid__line",
  gridLineSecond: "ps-grid__line--second",
  gridSort: "ps-grid__sort",
  gridSortOn: "ps-grid__sort--on",
  gridSortMark: "ps-grid__sort-mark",
  gridLoading: "ps-grid--loading",
  pagination: "ps-pagination",
  paginationPage: "ps-pagination__page",
} as const

export default GridSel
