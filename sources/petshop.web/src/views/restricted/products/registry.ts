// The views of the products: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { ProductListId } from "@root/generated/contract/presenter/restricted/products/list/ProductListScope.id"
import { ProductSearchBoxId } from "@root/generated/contract/presenter/restricted/products/list/search/ProductSearchBoxScope.id"
import { ProductImportId } from "@root/generated/contract/presenter/restricted/products/list/importing/ProductImportScope.id"
import { ProductDetailId } from "@root/generated/contract/presenter/restricted/products/detail/ProductDetailScope.id"
import { ProductCategoriesId } from "@root/generated/contract/presenter/restricted/products/categories/ProductCategoriesScope.id"

const view = onDemand(() => import("./views"))

export const PRODUCTS: Registration[] = [
  { id: ProductListId, view: view("ProductListView") },
  { id: ProductSearchBoxId, view: view("ProductSearchBoxView") },
  { id: ProductImportId, view: view("ProductImportView") },
  { id: ProductDetailId, view: view("ProductDetailView") },
  { id: ProductCategoriesId, view: view("ProductCategoriesView") },
]
