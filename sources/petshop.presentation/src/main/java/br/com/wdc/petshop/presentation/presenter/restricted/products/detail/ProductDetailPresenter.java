package br.com.wdc.petshop.presentation.presenter.restricted.products.detail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.FormChecks;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.BrDocuments;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryRow;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductDetail;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductFields;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.ProductCreate;
import br.com.wdc.petshop.api.catalog.ProductDelete;
import br.com.wdc.petshop.api.catalog.ProductGet;
import br.com.wdc.petshop.api.catalog.ProductUpdate;
import br.com.wdc.petshop.api.stock.StockStructs.StockMovementKind;
import br.com.wdc.petshop.i18n.Collation;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.TypedNumbers;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsPresenter.Lookups;
import br.com.wdc.petshop.presentation.presenter.restricted.products.detail.ProductDetailScope.Choice;
import br.com.wdc.petshop.presentation.presenter.restricted.products.detail.ProductDetailScope.Level;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.ProductListKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.movement.StockMovementKeys;

/**
 * A product's record: opened at once with the row the list had, then the product from the server (none: a new one, with
 * the catalog's tables alone); its data edited, saved (a new one gets its SKU and its address), discarded, and deleted
 * once confirmed (one already sold is only deactivated); its stock at each unit, and a door to move it. The tab is a
 * parameter of the record. Back, the list as it was.
 */
public class ProductDetailPresenter extends AbstractCubePresenter<PetshopApplication, ProductDetailScope> {

    /** The form as it came, to tell what changed. */
    private record Form(String name, String ean, String price, String cost, String tags, Boolean active,
            Long categoryId, Long supplierId) {
    }

    private record Loaded(Long productId, ProductDetail product, Lookups lookups) {
    }

    private ProductsPresenter concept;

    /** The product of the form at hand (or on its way): its id, or 0 for a new one. */
    private final Prop<Long> loadedFor = state("loadedFor");

    private Form loaded;

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed);

    /** The typed fields' checks; the choices are marked by check(). */
    private final FormChecks<Message> form;

    public ProductDetailPresenter(PetshopApplication app) {
        super(app, new ProductDetailScope());
        this.form = checksOf(this.scope);
        var s = this.scope;
        s.name.onInput(this::onName);
        s.ean.onInput(this::onEan);
        s.price.onInput(this::onPrice);
        s.cost.onInput(this::onCost);
        s.tags.onInput(this::onTags);
        s.onActive.bind(this::onActive);
        s.onCategory.bind(this::onCategory);
        s.onSupplier.bind(this::onSupplier);
        s.onTab.bind(this::onTab);
        s.onSave.bind(this::onSave);
        s.onDiscard.bind(this::onDiscard);
        s.onDelete.bind(this::onDelete);
        s.onBack.bind(this::onBack);
        s.onMoveStock.bind(this::onMoveStock);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new ProductDetailKeys(this.app, intent);
        this.concept = keys.concept();
        if (initialization) {
            var profile = this.app.getProfile();
            this.scope.canWrite.set(profile != null && CatalogStructs.WRITERS.contains(profile.profile()));
        }
        var productId = keys.product();
        this.scope.product.set(productId);
        this.scope.tab.set(keys.tab());
        var wanted = productId == null ? 0L : productId;
        if (!Objects.equals(wanted, this.loadedFor.get())) {
            var row = keys.row();
            if (row != null && row.id()
                    .equals(productId)) {
                showHeading(row);
            }
            open(productId);
        }
        keys.showInParent(this.scope);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new ProductDetailKeys(this.app, intent).withProduct(this.scope.product.get())
                .withTab(this.scope.tab.get());
    }

    // :: The form

    private void onName(String typed) {
        check();
    }

    private void onEan(String typed) {
        check();
    }

    private void onPrice(String typed) {
        check();
    }

    private void onCost(String typed) {
        check();
    }

    private void onTags(String typed) {
        check();
    }

    private void onActive(Integer active) {
        this.scope.active.set(active != null && active == 1);
        check();
    }

    private void onCategory(Long categoryId) {
        if (categoryId == null || this.scope.categoryOptions.get()
                .stream()
                .anyMatch(choice -> choice.id.equals(categoryId))) {
            this.scope.categoryId.set(categoryId);
            check();
        }
    }

    private void onSupplier(Long supplierId) {
        if (supplierId == null || this.scope.supplierOptions.get()
                .stream()
                .anyMatch(choice -> choice.id.equals(supplierId))) {
            this.scope.supplierId.set(supplierId);
            check();
        }
    }

    /** The tab is a parameter: written over the record's entry, no stop of its own for Back. */
    private void onTab(ProductDetailTab tab) {
        if (tab != null && tab != this.scope.tab.get()) {
            this.scope.tab.set(tab);
            this.app.replaceHistoryEntry();
        }
    }

    private void onSave() {
        var s = this.scope;
        if (!Boolean.TRUE.equals(s.canWrite.get())) {
            return;
        }
        this.form.submit();
        var fields = check();
        if (fields == null) {
            s.notice.set(Messages.productsDetailCheckFields());
            return;
        }
        var wasNew = s.product.get() == null;
        ProductRow saved;
        try {
            saved = wasNew ? this.app.actions()
                    .run(new ProductCreate().withFields(fields))
                    .product()
                    : this.app.actions()
                            .run(new ProductUpdate()
                                    .withProductId(s.product.get())
                                    .withFields(fields))
                            .product();
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            s.notice.set(ApiErrorMessages.of(refused));
            return;
        }
        // the tables' tags and counts changed
        this.concept.forget();
        var product = this.app.actions()
                .run(new ProductGet().withProductId(saved.id()))
                .product();
        s.product.set(saved.id());
        this.loadedFor.set(saved.id());
        showProduct(product);
        this.form.reset();
        check();
        s.notice.set(wasNew ? Messages.productsDetailCreated(saved.sku()) : Messages.productsDetailSaved());
        if (wasNew) {
            // the record has its product now: in place of the empty form's entry
            this.app.replaceHistoryEntry();
        }
    }

    private void onDiscard() {
        if (this.loaded != null) {
            showForm(this.loaded);
        }
        this.form.reset();
        this.scope.notice.set(null);
        check();
    }

    /** Deletes it once confirmed: one already sold is only deactivated, and stays. */
    private void onDelete() {
        var productId = this.scope.product.get();
        if (productId == null || !Boolean.TRUE.equals(this.scope.canWrite.get())) {
            return;
        }
        this.app.getDialogs()
                .confirm(this, Messages.productsDetailConfirmText(this.scope.title.get()), Messages
                        .productsDetailConfirmTitle(), yes -> {
                            if (Boolean.TRUE.equals(yes)) {
                                delete(productId);
                            }
                        });
    }

    private void delete(long productId) {
        var deactivated = this.app.actions()
                .run(new ProductDelete().withProductId(productId))
                .result()
                .deactivated();
        this.concept.forget();
        if (Boolean.TRUE.equals(deactivated)) {
            this.scope.active.set(false);
            if (this.loaded != null) {
                this.loaded = new Form(this.loaded.name(), this.loaded.ean(), this.loaded.price(), this.loaded.cost(),
                        this.loaded.tags(), false, this.loaded.categoryId(), this.loaded.supplierId());
            }
            check();
            this.scope.notice.set(Messages.productsDetailDeactivated());
            return;
        }
        // the record is gone: the list in its place, no entry of the record's left for Back
        new ProductListKeys(this.app).flipReplacing(ProductDetailKeys.PLACE);
    }

    /** From the state: the list comes back as it was, in place of the record. */
    private void onBack() {
        new ProductListKeys(this.app).flipReplacing();
    }

    private void onMoveStock() {
        var productId = this.scope.product.get();
        if (productId != null) {
            new StockMovementKeys(this.app).withProduct(productId)
                    .withKind(StockMovementKind.IN)
                    .flip();
        }
    }

    // :: Loading

    private void open(Long productId) {
        this.loadedFor.set(productId == null ? 0L : productId);
        var s = this.scope;
        s.loading.set(true);
        s.error.clear();
        s.notice.set(null);
        this.form.reset();
        this.load.start(() -> new Loaded(productId, productId == null ? null
                : this.app.actions()
                        .run(new ProductGet().withProductId(productId))
                        .product(),
                this.concept.lookups()));
    }

    private void loaded(Loaded loaded) {
        var s = this.scope;
        s.categoryOptions.set(categoryChoices(loaded.lookups()
                .categories()));
        s.supplierOptions.set(loaded.lookups()
                .suppliers()
                .stream()
                .map(supplier -> new Choice(supplier.id(), supplier.name()))
                .toList());
        if (loaded.product() != null) {
            showProduct(loaded.product());
        } else {
            s.sku.set("");
            s.title.set("");
            s.categoryPath.set(List.of());
            s.stockTotal.set(0);
            s.levels.set(List.of());
            this.loaded = new Form("", "", "", "", "", true, null, null);
            showForm(this.loaded);
        }
        s.loading.set(false);
        check();
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        if (caught instanceof ApiException refused && refused.is(CatalogStructs.Error.PRODUCT_NOT_FOUND)) {
            this.scope.error.set(1, Messages.productsDetailNotFound(String.valueOf(this.scope.product.get())));
            return;
        }
        this.scope.error.set(2, Messages.productsDetailOpenFailed());
    }

    // :: State

    private void showHeading(ProductRow row) {
        var s = this.scope;
        s.sku.set(row.sku());
        s.title.set(row.name());
        s.categoryPath.set(row.categoryPath());
        s.stockTotal.set(row.stock());
        s.stockStatus.set(row.stockStatus());
    }

    private void showProduct(ProductDetail product) {
        var s = this.scope;
        s.sku.set(product.sku());
        s.title.set(product.name());
        s.categoryPath.set(product.categoryPath());
        s.stockTotal.set(product.stock());
        s.stockStatus.set(product.stockStatus());
        s.levels.set(product.levels()
                .stream()
                .map(level -> new Level(level.unitId(), level.unitName(), level.quantity(), level.minimum(), level
                        .status(), level.batch(), level.expires()))
                .toList());
        this.loaded = new Form(product.name(), product.ean(), reais(product.price()), reais(product.cost()), String
                .join(", ", product.tags()), product.active(), product.categoryId(), product.supplierId());
        showForm(this.loaded);
    }

    private void showForm(Form form) {
        var s = this.scope;
        s.name.set(form.name());
        s.ean.set(form.ean());
        s.price.set(form.price());
        s.cost.set(form.cost());
        s.tags.set(form.tags());
        s.active.set(form.active());
        s.categoryId.set(form.categoryId());
        s.supplierId.set(form.supplierId());
    }

    private Form form() {
        var s = this.scope;
        return new Form(s.name.get(), s.ean.get(), s.price.get(), s.cost.get(), s.tags.get(), s.active.get(),
                s.categoryId.get(), s.supplierId.get());
    }

    /**
     * The fields' checks: the EAN at once, a price or cost typed wrong at once, what is missing once a save was tried.
     */
    private FormChecks<Message> checksOf(ProductDetailScope s) {
        return this.<Message>formChecks()
                .onSubmit(s.name, name -> name.isBlank() ? Messages.productsDetailNameRequired()
                        : null)
                .atOnce(s.ean, ean -> !ean.isBlank() && !BrDocuments.validEan13(ean.strip()) ? Messages
                        .productsDetailEanInvalid() : null)
                .atOnce(s.price, price -> !price.isBlank() && centsOf(price) == null ? Messages
                        .productsDetailPriceRequired() : null)
                .onSubmit(s.price, price -> centsOf(price) == null ? Messages.productsDetailPriceRequired() : null)
                .atOnce(s.cost, cost -> !cost.isBlank() && centsOf(cost) == null ? Messages.productsDetailCostRequired()
                        : null)
                .onSubmit(s.cost, cost -> centsOf(cost) == null ? Messages.productsDetailCostRequired() : null);
    }

    private Integer centsOf(String reais) {
        return TypedNumbers.cents(reais, this.app.language());
    }

    /** The choices' marks (once a save was tried), the margin, the change; the fields, when nothing is wrong. */
    private ProductFields check() {
        var s = this.scope;
        var submitted = this.form.isSubmitted();
        var name = s.name.get()
                .strip();
        var ean = s.ean.get()
                .strip();
        var price = centsOf(s.price.get());
        var cost = centsOf(s.cost.get());
        this.form.check();
        s.categoryError.set(submitted && s.categoryId.get() == null ? Messages.productsDetailCategoryRequired() : null);
        s.supplierError.set(submitted && s.supplierId.get() == null ? Messages.productsDetailSupplierRequired() : null);
        s.margin.set(price != null && cost != null && price > 0 ? (int) Math.round(10_000.0 * (price - cost) / price)
                : null);
        s.dirty.set(this.loaded != null && !this.loaded.equals(form()));
        if (!this.form.valid() || s.categoryId.get() == null || s.supplierId.get() == null) {
            return null;
        }
        return new ProductFields(name, ean, s.categoryId.get(), s.supplierId.get(), tagsOf(s.tags.get()), price, cost,
                s.active.get());
    }

    /** The tags typed, comma-separated, lowercased, each once. */
    static List<String> tagsOf(String typed) {
        var tags = new LinkedHashSet<String>();
        Arrays.stream(typed == null ? new String[0] : typed.split(","))
                .map(tag -> tag.strip()
                        .toLowerCase(Locale.ROOT))
                .filter(tag -> !tag.isEmpty())
                .forEach(tags::add);
        return List.copyOf(tags);
    }

    /** The leaf categories (only they take products), each by its path, in the user's order. */
    private List<Choice> categoryChoices(List<CategoryRow> categories) {
        var byId = new HashMap<Long, CategoryRow>();
        var parents = new HashSet<Long>();
        for (var category : categories) {
            byId.put(category.id(), category);
            if (category.parentId() != null) {
                parents.add(category.parentId());
            }
        }
        var collator = Collation.of(this.app.language());
        var choices = new ArrayList<Choice>();
        for (var category : categories) {
            if (parents.contains(category.id())) {
                continue;
            }
            var names = new ArrayList<String>();
            for (var at = category; at != null && names.size() < 10; at = at.parentId() == null ? null
                    : byId.get(at.parentId())) {
                names.add(0, at.name());
            }
            choices.add(new Choice(category.id(), String.join(" › ", names)));
        }
        choices.sort((a, b) -> collator.compare(a.label, b.label));
        return List.copyOf(choices);
    }

    /** An amount as its field shows it, in the page's language. */
    private String reais(Integer cents) {
        return cents == null ? "" : TypedNumbers.reais(cents, this.app.language());
    }
}
