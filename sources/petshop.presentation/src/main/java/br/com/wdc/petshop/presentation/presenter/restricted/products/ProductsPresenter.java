package br.com.wdc.petshop.presentation.presenter.restricted.products;

import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryRow;
import br.com.wdc.petshop.api.catalog.CategoryQuery;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.TagCount;
import br.com.wdc.petshop.api.catalog.TagQuery;
import br.com.wdc.petshop.api.supplier.SupplierQuery;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierSort;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.ProductListKeys;

/**
 * The section {@code products}, which draws nothing: it asks the shell to enter, owns the list's state (read from the
 * address, published to it) and, alone on the path, goes on to the list. The list and the record are its children: they
 * find it in the keys ({@link ProductsKeys#concept}) and hand it the state they change. It also holds the catalog's
 * tables the screens choose from (the categories, the tags, the suppliers), read once, off the turn, by the first who
 * asks; whoever changes the catalog forgets them.
 */
public class ProductsPresenter extends AbstractCubePresenter<PetshopApplication, ProductsScope> {

    /** The most suppliers the record offers. */
    public static final int MAX_SUPPLIERS = 100;

    /** A supplier to choose. */
    public record SupplierOption(Long id, String name) {
    }

    /** The catalog's tables the screens choose from. */
    public record Lookups(List<CategoryRow> categories, List<TagCount> tags, List<SupplierOption> suppliers) {
    }

    // an immutable record, published whole: volatile is all its readers need
    @SuppressWarnings("java:S3077")
    private volatile Lookups lookups;

    public ProductsPresenter(PetshopApplication app) {
        super(app, new ProductsScope());
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new ProductsKeys(this.app, intent);
        var shell = keys.shell();
        if (!shell.allowEntry(Section.PRODUCTS, intent)) {
            return false;
        }
        keys.withConcept(this);
        moveTo(keys.where());
        if (deepest) {
            // the section alone is no screen: the list, with the intent in transit
            this.app.flip(ProductListKeys.PLACE, intent);
            return false;
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new ProductsKeys(this.app, intent).withWhere(where());
    }

    /** Where the list is. */
    public ProductsWhere where() {
        return this.scope.where.get();
    }

    /** The list hands its state back, before the address is published. */
    public void moveTo(ProductsWhere where) {
        this.scope.where.set(where);
    }

    /** The catalog's tables: read the first time, off the turn of the actions (inside a delivery). */
    public Lookups lookups() {
        var held = this.lookups;
        if (held != null) {
            return held;
        }
        var actions = this.app.actions();
        held = new Lookups(actions.run(new CategoryQuery())
                .categories(),
                actions.run(new TagQuery())
                        .tags(),
                actions.run(new SupplierQuery()
                        .withSort(List.of(SortTerm.asc(SupplierSort.NAME)))
                        .withSize(MAX_SUPPLIERS))
                        .page()
                        .items()
                        .stream()
                        .map(row -> new SupplierOption(row.id(), row.name()))
                        .toList());
        this.lookups = held;
        return held;
    }

    /** The catalog changed (a product saved, an import, the categories): its tables are read again when asked. */
    public void forget() {
        this.lookups = null;
    }
}
