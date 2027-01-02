// The views of the products: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { ProductListEmitter } from "@root/generated/contract/presenter/restricted/products/list/ProductListScope"
import { ProductSearchBoxEmitter } from "@root/generated/contract/presenter/restricted/products/list/search/ProductSearchBoxScope"
import { ProductImportEmitter } from "@root/generated/contract/presenter/restricted/products/list/importing/ProductImportScope"
import { ProductDetailEmitter } from "@root/generated/contract/presenter/restricted/products/detail/ProductDetailScope"
import { ProductCategoriesEmitter } from "@root/generated/contract/presenter/restricted/products/categories/ProductCategoriesScope"

const view = onDemand(() => import("./views"))

export const PRODUCTS: Registration[] = [
  { emitter: ProductListEmitter, view: view("ProductListView") },
  { emitter: ProductSearchBoxEmitter, view: view("ProductSearchBoxView") },
  { emitter: ProductImportEmitter, view: view("ProductImportView") },
  { emitter: ProductDetailEmitter, view: view("ProductDetailView") },
  { emitter: ProductCategoriesEmitter, view: view("ProductCategoriesView") },
]
