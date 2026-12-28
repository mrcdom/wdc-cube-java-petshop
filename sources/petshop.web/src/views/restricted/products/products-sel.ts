/** The CSS selectors of the products module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./products.scss"

const ProductsSel = {
  ...GlobalSel,

  active: "ps-products__active",
  advanced: "ps-products__advanced",
  advancedContent: "ps-products__advanced-content",
  advancedPrice: "ps-products__advanced-price",
  advancedTrigger: "ps-products__advanced-trigger",
  productsFormActions: "ps-products__form-actions",
  head: "ps-products__head",
  headText: "ps-products__head-text",
  importColumns: "ps-products__import-columns",
  importErrors: "ps-products__import-errors",
  importProgress: "ps-products__import-progress",
  importSummary: "ps-products__import-summary",
  loading: "ps-products__loading",
  margin: "ps-products__margin",
  pageSize: "ps-products__page-size",
  photo: "ps-products__photo",
  priceBucket: "ps-products__price-bucket",
  priceBucketOn: "ps-products__price-bucket--on",
  priceBucketCount: "ps-products__price-bucket-count",
  priceBuckets: "ps-products__price-buckets",
  searchBox: "ps-products__search-box",
  searchCount: "ps-products__search-count",
  searchKind: "ps-products__search-kind",
  searchList: "ps-products__search-list",
  searchMeta: "ps-products__search-meta",
  searchOption: "ps-products__search-option",
  searchOptionActive: "ps-products__search-option--active",
  searchValue: "ps-products__search-value",
  tag: "ps-products__tag",
  tagEmpty: "ps-products__tag--empty",
  tagOn: "ps-products__tag--on",
  tagCloud: "ps-products__tag-cloud",
  tagCount: "ps-products__tag-count",
  thumb: "ps-products__thumb",
} as const

export default ProductsSel
