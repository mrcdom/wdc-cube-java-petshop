package br.com.wdc.petshop.presentation.presenter.restricted.products.detail;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Collator;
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
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.MoneyText;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsPresenter.Lookups;
import br.com.wdc.petshop.presentation.presenter.restricted.products.detail.ProductDetailScope.Choice;
import br.com.wdc.petshop.presentation.presenter.restricted.products.detail.ProductDetailScope.Level;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.ProductListKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.movement.StockMovementKeys;

/**
 * A product's record: opened at once with the row the list had, then the product from the server (none: a new one,
 * with the catalog's tables alone); its data edited, saved (a new one gets its SKU and its address), discarded, and
 * deleted once confirmed (one already sold is only deactivated); its stock at each unit, and a door to move it. The
 * tab is a parameter of the record. Back, the list as it was.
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
    private Long loadedFor;

    private Form loaded;

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed);

    public ProductDetailPresenter(PetshopApplication app) {
        super(app, new ProductDetailScope());
        var s = this.scope;
        s.onSyncName.bind(this::onSyncName);
        s.onSyncEan.bind(this::onSyncEan);
        s.onSyncPrice.bind(this::onSyncPrice);
        s.onSyncCost.bind(this::onSyncCost);
        s.onSyncTags.bind(this::onSyncTags);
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
        if (!Objects.equals(wanted, this.loadedFor)) {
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

    private void onSyncName(String typed) {
        this.scope.name.setSilently(typed == null ? "" : typed);
        check();
    }

    private void onSyncEan(String typed) {
        this.scope.ean.setSilently(typed == null ? "" : typed);
        check();
    }

    private void onSyncPrice(String typed) {
        this.scope.price.setSilently(typed == null ? "" : typed);
        check();
    }

    private void onSyncCost(String typed) {
        this.scope.cost.setSilently(typed == null ? "" : typed);
        check();
    }

    private void onSyncTags(String typed) {
        this.scope.tags.setSilently(typed == null ? "" : typed);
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
    private void onTab(String tab) {
        if (tab != null && ProductDetailKeys.TABS.contains(tab) && !tab.equals(this.scope.tab.get())) {
            this.scope.tab.set(tab);
            this.app.replaceHistoryEntry();
        }
    }

    private void onSave() {
        var s = this.scope;
        if (!Boolean.TRUE.equals(s.canWrite.get())) {
            return;
        }
        s.submitted.set(true);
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
                            .run(new ProductUpdate().withProductId(s.product.get())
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
        this.loadedFor = saved.id();
        showProduct(product);
        s.submitted.set(false);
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
        this.scope.submitted.set(false);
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
                            if (yes) {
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
        this.loadedFor = productId == null ? 0L : productId;
        var s = this.scope;
        s.loading.set(true);
        s.error.clear();
        s.notice.set(null);
        s.submitted.set(false);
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
        this.loadedFor = null;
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

    /** What is wrong shown (the EAN at once, the rest once a save was tried), the margin, the change; the fields. */
    private ProductFields check() {
        var s = this.scope;
        var submitted = Boolean.TRUE.equals(s.submitted.get());
        var name = s.name.get()
                .strip();
        var ean = s.ean.get()
                .strip();
        var price = MoneyText.centsOf(s.price.get());
        var cost = MoneyText.centsOf(s.cost.get());
        var eanWrong = !ean.isEmpty() && !validEan(ean);
        s.nameError.set(submitted && name.isEmpty() ? Messages.productsDetailNameRequired() : null);
        s.eanError.set(eanWrong ? Messages.productsDetailEanInvalid() : null);
        s.priceError.set((submitted || !s.price.get()
                .isBlank()) && price == null ? Messages.productsDetailPriceRequired() : null);
        s.costError.set((submitted || !s.cost.get()
                .isBlank()) && cost == null ? Messages.productsDetailCostRequired() : null);
        s.categoryError.set(submitted && s.categoryId.get() == null ? Messages.productsDetailCategoryRequired() : null);
        s.supplierError.set(submitted && s.supplierId.get() == null ? Messages.productsDetailSupplierRequired() : null);
        s.margin.set(price != null && cost != null && price > 0 ? (int) Math.round(10_000.0 * (price - cost) / price)
                : null);
        s.dirty.set(this.loaded != null && !this.loaded.equals(form()));
        if (name.isEmpty() || eanWrong || price == null || cost == null || s.categoryId.get() == null || s.supplierId
                .get() == null) {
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
        var collator = Collator.getInstance(Locale.forLanguageTag(this.app.clientLocale()
                .language()));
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

    private static String reais(Integer cents) {
        return cents == null ? "" : BigDecimal.valueOf(cents, 2)
                .setScale(2, RoundingMode.UNNECESSARY)
                .toPlainString();
    }

    /** An EAN-13 whose check digit holds. */
    static boolean validEan(String ean) {
        if (!ean.matches("\\d{13}")) {
            return false;
        }
        var sum = 0;
        for (var i = 0; i < 12; i++) {
            sum += (ean.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
        }
        return (10 - sum % 10) % 10 == ean.charAt(12) - '0';
    }
}
