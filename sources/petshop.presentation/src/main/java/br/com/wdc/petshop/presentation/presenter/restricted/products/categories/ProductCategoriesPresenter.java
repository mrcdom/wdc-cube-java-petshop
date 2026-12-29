package br.com.wdc.petshop.presentation.presenter.restricted.products.categories;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.lang.Coded;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryFields;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryRelationKind;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryRow;
import br.com.wdc.petshop.api.catalog.CatalogStructs.Relation;
import br.com.wdc.petshop.api.catalog.CategoryQuery;
import br.com.wdc.petshop.api.catalog.CategoryUpdate;
import br.com.wdc.petshop.api.catalog.CategoryUpdate.CategoryModel;
import br.com.wdc.petshop.i18n.Collation;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.StorageKeys;
import br.com.wdc.petshop.presentation.TypedText;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.products.categories.ProductCategoriesScope.Concept;
import br.com.wdc.petshop.presentation.presenter.restricted.products.categories.ProductCategoriesScope.Graph;
import br.com.wdc.petshop.presentation.presenter.restricted.products.categories.ProductCategoriesScope.Item;
import br.com.wdc.petshop.presentation.presenter.restricted.products.categories.ProductCategoriesScope.Link;
import br.com.wdc.petshop.presentation.presenter.restricted.products.categories.ProductCategoriesScope.LinkKind;
import br.com.wdc.petshop.presentation.presenter.restricted.products.categories.ProductCategoriesScope.MenuOption;
import br.com.wdc.petshop.presentation.presenter.restricted.products.categories.ProductCategoriesScope.ParentOption;
import br.com.wdc.petshop.presentation.presenter.restricted.products.categories.ProductCategoriesScope.RelationItem;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.ProductListKeys;

/**
 * The category model's editor: the model (the tree, each category's attributes, the "is a" and "compatible with"
 * relations) edited in a working copy here, drawn by the graph editor, and saved whole. The category in focus is in the
 * address; the graph's view and the concepts' places in the whole catalog are the user's preference (the client's
 * persistent storage). A category with products or subcategories does not leave; a parent never makes a cycle.
 */
public class ProductCategoriesPresenter extends AbstractCubePresenter<PetshopApplication, ProductCategoriesScope> {

    /** The longest name, and the most attributes. */
    public static final int MAX_NAME = 60;

    public static final int MAX_ATTRIBUTES = 20;

    /** A category of the working copy. */
    record Category(long id, Long parentId, String name, List<String> attributes, List<Relation> relations) {
    }

    private ProductsPresenter concept;

    /** The working copy, in the server's order; {@code null} before it came. */
    private List<Category> model;

    /** The server's products of each category (its own and its descendants'). */
    private Map<Long, Integer> counts = Map.of();

    /** The concepts' places in the whole catalog's graph. */
    private final Map<String, double[]> places = new LinkedHashMap<>();

    private final Delivery<List<CategoryRow>> load = this.<List<CategoryRow>>delivery(this::loaded, this::loadFailed);

    public ProductCategoriesPresenter(PetshopApplication app) {
        super(app, new ProductCategoriesScope());
        var s = this.scope;
        s.onSelect.bind(this::onSelect);
        s.name.onInput(this::onName);
        s.attributes.onInput(this::onAttributes);
        s.onParent.bind(this::onParent);
        s.onAddChild.bind(this::onAddChild);
        s.onAddRoot.bind(this::onAddRoot);
        s.onDelete.bind(this::onDelete);
        s.onRemoveRelation.bind(this::onRemoveRelation);
        s.onConnect.bind(this::onConnect);
        s.onRename.bind(this::onRename);
        s.onMoveConcept.bind(this::onMoveConcept);
        s.onMenu.bind(this::onMenu);
        s.onGraphView.bind(this::onGraphView);
        s.onSave.bind(this::onSave);
        s.onDiscard.bind(this::onDiscard);
        s.onBack.bind(this::onBack);
        s.onShowProducts.bind(this::onShowProducts);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new ProductCategoriesKeys(this.app, intent);
        this.concept = keys.concept();
        if (initialization) {
            var profile = this.app.getProfile();
            this.scope.canWrite.set(profile != null && CatalogStructs.WRITERS.contains(profile.profile()));
            var store = this.app.clientPersistentStore();
            this.scope.graphView.set(Objects.requireNonNullElse(
                    Coded.of(GraphExtent.values(), store.get(StorageKeys.CATEGORY_GRAPH)), GraphExtent.BRANCH));
            readPlaces(store.get(StorageKeys.CATEGORY_PLACES));
            reload();
        }
        this.scope.focus.set(keys.focus());
        if (this.model != null) {
            showFocus();
        }
        keys.showInParent(this.scope);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new ProductCategoriesKeys(this.app, intent).withFocus(this.scope.focus.get());
    }

    // :: Events

    private void onSelect(Long categoryId) {
        var chosen = categoryId == null || categoryId <= 0 ? null : categoryId;
        if (!Objects.equals(chosen, this.scope.focus.get())) {
            focusOn(chosen);
        }
    }

    private void onName(String typed) {
        rename(this.scope.focus.get(), typed);
    }

    private void onAttributes(String typed) {
        var category = find(this.scope.focus.get());
        if (category == null || this.model == null) {
            return;
        }
        var attributes = attributesOf(typed);
        if (!attributes.equals(category.attributes())) {
            replace(new Category(category.id(), category.parentId(), category.name(), attributes, category
                    .relations()));
            changed();
        }
    }

    private void onParent(Long parentId) {
        var category = find(this.scope.focus.get());
        var chosen = parentId == null || parentId <= 0 ? null : parentId;
        if (category == null || Objects.equals(category.parentId(), chosen) || chosen != null && (find(chosen) == null
                || descendantsOf(category.id()).contains(chosen) || chosen == category.id())) {
            return;
        }
        replace(new Category(category.id(), chosen, category.name(), category.attributes(), category.relations()));
        changed();
    }

    private void onAddChild() {
        addCategory(this.scope.focus.get());
    }

    private void onAddRoot() {
        addCategory(null);
    }

    private void onDelete() {
        var category = find(this.scope.focus.get());
        if (category == null || !Boolean.TRUE.equals(this.scope.canDelete.get())) {
            return;
        }
        this.model = this.model.stream()
                .filter(each -> each.id() != category.id())
                .map(each -> new Category(each.id(), each.parentId(), each.name(), each.attributes(), each.relations()
                        .stream()
                        .filter(relation -> relation.targetId() != category.id())
                        .toList()))
                .toList();
        changed();
        focusOn(category.parentId());
    }

    private void onRemoveRelation(CategoryRelationKind kind, Long targetId) {
        var category = find(this.scope.focus.get());
        if (category == null || targetId == null) {
            return;
        }
        replace(new Category(category.id(), category.parentId(), category.name(), category.attributes(), category
                .relations()
                .stream()
                .filter(relation -> !(relation.kind()
                        .equals(kind)
                        && relation.targetId()
                                .equals(targetId)))
                .toList()));
        changed();
    }

    /** Two concepts linked: the first becomes compatible with the second. */
    private void onConnect(String from, String to) {
        var source = find(categoryIdOf(from));
        var target = find(categoryIdOf(to));
        if (source == null || target == null || source.id() == target.id()) {
            return;
        }
        if (source.relations()
                .stream()
                .anyMatch(relation -> relation.targetId()
                        .equals(target.id()))) {
            this.scope.notice.set(Messages.productsCategoriesAlreadyRelated(source.name(), target.name()));
            return;
        }
        var relations = new ArrayList<>(source.relations());
        relations.add(new Relation(CategoryRelationKind.COMPATIBLE_WITH, target.id()));
        replace(new Category(source.id(), source.parentId(), source.name(), source.attributes(), List.copyOf(
                relations)));
        this.scope.notice.set(Messages.productsCategoriesRelationCreated(source.name(), Messages
                .productsCategoriesRelationsCompatibleWith(), target.name()));
        changed();
    }

    private void onRename(String conceptId, String name) {
        rename(categoryIdOf(conceptId), name);
    }

    /** The whole catalog's arrangement is the user's: kept in the client; the branch's places are computed. */
    private void onMoveConcept(String conceptId, Integer x, Integer y) {
        if (this.scope.graphView.get() != GraphExtent.ALL || categoryIdOf(conceptId) == null || x == null
                || y == null) {
            return;
        }
        this.places.put(conceptId, new double[] { x, y });
        this.app.clientPersistentStore()
                .set(StorageKeys.CATEGORY_PLACES, placesText());
    }

    private void onMenu(MenuOption option, String conceptId) {
        var id = categoryIdOf(conceptId);
        var category = find(id);
        if (category == null || option == null) {
            return;
        }
        switch (option) {
        case FOCUS -> focusOn(id);
        case ADD_CHILD -> addCategory(id);
        case PRODUCTS -> showProducts(id);
        case DELETE -> {
            focusOn(id);
            if (Boolean.TRUE.equals(this.scope.canDelete.get())) {
                onDelete();
            } else {
                this.scope.notice.set(Messages.productsCategoriesCannotDelete(category.name(), this.scope.deleteHint
                        .get()));
            }
        }
        default -> {
            // another kind of change asks nothing of the graph
        }
        }
    }

    private void onGraphView(GraphExtent view) {
        if (view != null && view != this.scope.graphView.get()) {
            this.scope.graphView.set(view);
            this.app.clientPersistentStore()
                    .set(StorageKeys.CATEGORY_GRAPH, Coded.codeOf(view));
            showGraph();
        }
    }

    private void onSave() {
        if (this.model == null || !Boolean.TRUE.equals(this.scope.canWrite.get())) {
            return;
        }
        var unnamed = this.model.stream()
                .filter(category -> category.name()
                        .isBlank())
                .findFirst()
                .orElse(null);
        if (unnamed != null) {
            this.scope.notice.set(Messages.productsCategoriesUnnamed());
            focusOn(unnamed.id());
            return;
        }
        List<CategoryRow> saved;
        try {
            this.app.actions()
                    .run(new CategoryUpdate().withModel(new CategoryModel(this.model.stream()
                            .map(category -> new CategoryFields(category.id(), category.parentId(), category.name(),
                                    category.attributes(), category.relations()))
                            .toList())));
            saved = this.app.actions()
                    .run(new CategoryQuery())
                    .categories();
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            this.scope.notice.set(ApiErrorMessages.of(refused));
            return;
        }
        this.concept.forget();
        show(saved);
        this.scope.notice.set(Messages.productsCategoriesSaved());
    }

    private void onDiscard() {
        this.scope.notice.set(null);
        reload();
    }

    private void onBack() {
        new ProductListKeys(this.app).flipReplacing();
    }

    private void onShowProducts() {
        showProducts(this.scope.focus.get());
    }

    // :: Loading

    private void reload() {
        this.scope.loading.set(true);
        this.load.start(() -> this.app.actions()
                .run(new CategoryQuery())
                .categories());
    }

    private void loaded(List<CategoryRow> categories) {
        this.scope.loading.set(false);
        this.scope.error.clear();
        show(categories);
    }

    private void loadFailed(Exception caught) {
        this.scope.loading.set(false);
        this.scope.error.set(1, Messages.productsCategoriesLoadFailed());
    }

    /** The server's model becomes the working copy. */
    private void show(List<CategoryRow> categories) {
        this.model = categories.stream()
                .map(row -> new Category(row.id(), row.parentId(), row.name(), List.copyOf(row.attributes()), List
                        .copyOf(row.relations())))
                .toList();
        var held = new HashMap<Long, Integer>();
        categories.forEach(row -> held.put(row.id(), row.productCount()));
        this.counts = held;
        this.scope.dirty.set(false);
        showItems();
        showFocus();
    }

    // :: The working copy

    private Category find(Long id) {
        if (id == null || this.model == null) {
            return null;
        }
        return this.model.stream()
                .filter(category -> category.id() == id)
                .findFirst()
                .orElse(null);
    }

    private void replace(Category category) {
        this.model = this.model.stream()
                .map(each -> each.id() == category.id() ? category : each)
                .toList();
    }

    /** The categories under {@code id}, at any depth: the model walked once, by its children, level by level. */
    private Set<Long> descendantsOf(long id) {
        var children = new HashMap<Long, List<Long>>();
        for (var category : this.model) {
            if (category.parentId() != null) {
                children.computeIfAbsent(category.parentId(), _ -> new ArrayList<>())
                        .add(category.id());
            }
        }
        var ids = new HashSet<Long>();
        var next = new ArrayDeque<Long>(children.getOrDefault(id, List.of()));
        while (!next.isEmpty()) {
            var child = next.poll();
            if (ids.add(child)) {
                next.addAll(children.getOrDefault(child, List.of()));
            }
        }
        return ids;
    }

    private void addCategory(Long parentId) {
        if (this.model == null || parentId != null && find(parentId) == null) {
            return;
        }
        var id = this.model.stream()
                .mapToLong(Category::id)
                .max()
                .orElse(0) + 1;
        var next = new ArrayList<>(this.model);
        next.add(new Category(id, parentId, Messages.productsCategoriesNewCategory()
                .in(this.app.language()), List.of(), List.of()));
        this.model = List.copyOf(next);
        var held = new HashMap<>(this.counts);
        held.put(id, 0);
        this.counts = held;
        changed();
        focusOn(id);
    }

    private void rename(Long id, String typed) {
        var category = find(id);
        var name = TypedText.cut(typed == null ? "" : typed.strip(), MAX_NAME);
        if (category == null || name.isEmpty() || name.equals(category.name())) {
            return;
        }
        replace(new Category(category.id(), category.parentId(), name, category.attributes(), category.relations()));
        if (Objects.equals(id, this.scope.focus.get())) {
            this.scope.name.setSilently(name);
        }
        changed();
    }

    /** The attributes typed, one a line: trimmed, each once, at most {@value #MAX_ATTRIBUTES}. */
    static List<String> attributesOf(String typed) {
        var attributes = new LinkedHashSet<String>();
        for (var line : (typed == null ? "" : typed).split("\n")) {
            var attribute = line.strip();
            if (!attribute.isEmpty() && attributes.size() < MAX_ATTRIBUTES) {
                attributes.add(attribute);
            }
        }
        return List.copyOf(attributes);
    }

    // :: State

    private void focusOn(Long id) {
        this.scope.focus.set(id);
        showFocus();
    }

    /** The model changed: marked, the tree and the focus drawn again. */
    private void changed() {
        this.scope.dirty.set(true);
        showItems();
        showFocus();
    }

    private void showItems() {
        this.scope.items.set(this.model.stream()
                .map(category -> new Item(category.id(), category.parentId(), category.name(), this.counts.getOrDefault(
                        category.id(), 0)))
                .toList());
    }

    /** The form and the graph of the category in focus. */
    private void showFocus() {
        var s = this.scope;
        var category = find(s.focus.get());
        s.name.set(category == null ? "" : category.name());
        s.attributes.set(category == null ? "" : String.join("\n", category.attributes()));
        s.parentId.set(category == null ? null : category.parentId());
        var count = category == null ? 0 : this.counts.getOrDefault(category.id(), 0);
        var hasChildren = category != null && this.model.stream()
                .anyMatch(each -> Objects.equals(each.parentId(), category.id()));
        s.focusCount.set(count);
        s.focusHasChildren.set(hasChildren);
        s.canDelete.set(category != null && count == 0 && !hasChildren);
        s.deleteHint.set(category == null ? null : deleteHintOf(count, hasChildren));
        s.relations.set(category == null ? List.of()
                : category.relations()
                        .stream()
                        .map(this::relationItemOf)
                        .toList());
        s.parentOptions.set(parentOptions(category));
        showGraph();
    }

    /** The top level, and every category the focus may go inside: neither itself nor one of its descendants. */
    private List<ParentOption> parentOptions(Category focus) {
        var blocked = focus == null ? Set.<Long>of() : descendantsOf(focus.id());
        var collator = Collation.of(this.app.language());
        var options = this.model.stream()
                .filter(category -> focus == null || category.id() != focus.id() && !blocked.contains(category.id()))
                .map(category -> new ParentOption(category.id(), pathOf(category.id())))
                .sorted((a, b) -> collator.compare(a.path, b.path))
                .toList();
        var all = new ArrayList<ParentOption>();
        all.add(new ParentOption(null, ""));
        all.addAll(options);
        return List.copyOf(all);
    }

    private String pathOf(long id) {
        var names = new ArrayList<String>();
        for (var at = find(id); at != null && names.size() < 10; at = find(at.parentId())) {
            names.add(0, at.name());
        }
        return String.join(" › ", names);
    }

    /**
     * The graph: in the branch, the focus's parent, itself, its children and its relations' targets, at places computed
     * here (the same focus, the same drawing); with no focus, the top level; in the whole catalog, the places the user
     * arranged (or none, for the editor's tree layout).
     */
    private void showGraph() {
        var focus = find(this.scope.focus.get());
        var whole = this.scope.graphView.get() == GraphExtent.ALL;
        Map<Long, double[]> placed;
        if (whole) {
            placed = wholePlaces();
        } else {
            placed = focus == null ? topPlaces() : branchPlaces(focus);
        }
        var concepts = new ArrayList<Concept>();
        var links = new ArrayList<Link>();
        for (var category : this.model) {
            var at = placed.get(category.id());
            if (at != null) {
                // in the branch, only the focus shows its attributes: the drawing stays readable
                var shows = whole || focus != null && category.id() == focus.id() || focus == null && category
                        .parentId() == null;
                concepts.add(new Concept(conceptId(category.id()), category.name(), category.parentId() == null,
                        at[0], at[1], shows ? category.attributes() : List.of()));
                addLinks(category, placed, links);
            }
        }
        var positioned = !whole || this.model.stream()
                .allMatch(category -> this.places.containsKey(conceptId(category.id())));
        // the same drawing is not sent again (the editor would lose what the user arranged)
        this.scope.graph.set(new Graph(List.copyOf(concepts), List.copyOf(links), positioned));
    }

    /** The whole catalog: where the user arranged each category, the corner for one not arranged. */
    private Map<Long, double[]> wholePlaces() {
        var placed = new LinkedHashMap<Long, double[]>();
        for (var category : this.model) {
            placed.put(category.id(), this.places.getOrDefault(conceptId(category.id()), new double[] { 0, 0 }));
        }
        return placed;
    }

    /** No focus: the top level, three to a row. */
    private Map<Long, double[]> topPlaces() {
        var placed = new LinkedHashMap<Long, double[]>();
        var roots = this.model.stream()
                .filter(category -> category.parentId() == null)
                .toList();
        for (var i = 0; i < roots.size(); i++) {
            placed.put(roots.get(i)
                    .id(), new double[] { 20 + (i % 3) * 205, 30 + (i / 3) * 170 });
        }
        return placed;
    }

    /** A focus's branch: its parent above it, its children below, its relations' targets on its right. */
    private Map<Long, double[]> branchPlaces(Category focus) {
        var placed = new LinkedHashMap<Long, double[]>();
        var parent = find(focus.parentId());
        var children = this.model.stream()
                .filter(category -> Objects.equals(category.parentId(), focus.id()))
                .toList();
        var perRow = 3;
        var width = Math.min(children.size(), perRow) * 205;
        var center = Math.max(20, width / 2.0 - 95);
        if (parent != null) {
            placed.put(parent.id(), new double[] { center, 20 });
        }
        var focusY = parent != null ? 140 : 30;
        placed.put(focus.id(), new double[] { center, focusY });
        var childrenY = focusY + 90 + focus.attributes()
                .size() * 22;
        for (var i = 0; i < children.size(); i++) {
            placed.put(children.get(i)
                    .id(), new double[] { 20 + (i % perRow) * 205, childrenY + (i / perRow) * 110 });
        }
        var right = Math.max(width, center + 240) + 80;
        for (var i = 0; i < focus.relations()
                .size(); i++) {
            placed.putIfAbsent(focus.relations()
                    .get(i)
                    .targetId(), new double[] { right, focusY + i * 90 });
        }
        return placed;
    }

    /** A category's links to what is drawn: from its parent, to its relations' targets. */
    private static void addLinks(Category category, Map<Long, double[]> placed, List<Link> links) {
        if (category.parentId() != null && placed.containsKey(category.parentId())) {
            links.add(new Link(conceptId(category.parentId()), conceptId(category.id()), LinkKind.CONTAINS));
        }
        for (var relation : category.relations()) {
            if (placed.containsKey(relation.targetId())) {
                links.add(new Link(conceptId(category.id()), conceptId(relation.targetId()), linkOf(relation.kind())));
            }
        }
    }

    private void showProducts(Long id) {
        var where = this.concept.where();
        this.concept.moveTo(where.filtered(where.search(), where.name(), where.sku(), id, where.tags(), where
                .priceMin(), where.priceMax(), where.stock()));
        new ProductListKeys(this.app).flip();
    }

    // :: The concepts' places

    static String conceptId(long id) {
        return "c" + id;
    }

    static Long categoryIdOf(String conceptId) {
        return conceptId != null && conceptId.matches("c\\d{1,18}") ? Long.valueOf(conceptId.substring(1)) : null;
    }

    /** {@code c1:10,20;c2:30,40}: what the client keeps; whatever does not read is left out. */
    private void readPlaces(String text) {
        if (text == null) {
            return;
        }
        for (var entry : text.split(";")) {
            var parts = entry.split("[:,]");
            if (parts.length == 3 && categoryIdOf(parts[0]) != null) {
                try {
                    this.places.put(parts[0], new double[] { Double.parseDouble(parts[1]), Double.parseDouble(
                            parts[2]) });
                } catch (NumberFormatException _) {
                    // a place that does not read is the layout's
                }
            }
        }
    }

    private String placesText() {
        var out = new StringBuilder();
        this.places.forEach((id, at) -> {
            if (!out.isEmpty()) {
                out.append(';');
            }
            out.append(id)
                    .append(':')
                    .append(Math.round(at[0]))
                    .append(',')
                    .append(Math.round(at[1]));
        });
        return out.toString();
    }

    /** How the graph draws a relation. */
    private static LinkKind linkOf(CategoryRelationKind kind) {
        return switch (kind) {
        case IS_A -> LinkKind.IS_A;
        case COMPATIBLE_WITH -> LinkKind.COMPATIBLE_WITH;
        };
    }

    /** A relation as the panel lists it: the target's name, or its key when it is gone. */
    private RelationItem relationItemOf(Relation relation) {
        var target = find(relation.targetId());
        var name = target == null ? "#" + relation.targetId() : target.name();
        return new RelationItem(relation.kind(), relation.targetId(), name);
    }

    /** Why a category cannot go: its products, or its children; none when it may. */
    private static Message deleteHintOf(long count, boolean hasChildren) {
        if (count > 0) {
            return Messages.productsCategoriesHintProducts();
        }
        return hasChildren ? Messages.productsCategoriesHintChildren() : null;
    }
}
