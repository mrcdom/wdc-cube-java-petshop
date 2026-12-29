package br.com.wdc.petshop.api.impl.report;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.catalog.AuxCategoryTree;
import br.com.wdc.petshop.api.report.ReportStructs;
import br.com.wdc.petshop.api.report.ReportStructs.ReportNode;
import br.com.wdc.petshop.api.report.ReportStructs.ReportNodeKind;
import br.com.wdc.petshop.api.report.TreeReportGet;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.breed.Breed;
import br.com.wdc.petshop.domain.breed.BreedCriteria;
import br.com.wdc.petshop.domain.category.CategoryRoots;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCategory;
import br.com.wdc.petshop.domain.service.ServiceCriteria;
import br.com.wdc.petshop.domain.service.ServicePrice;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.species.SpeciesCriteria;
import br.com.wdc.petshop.domain.stocklevel.StockLevelCriteria;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/**
 * A report's tree, as the TypeScript pet shop's {@code catalog_reports} and {@code care_reports}: the paid revenue over
 * the category tree (the first products of each leaf), the top categories with their first products, the stock's value
 * over the category tree, the visited pets by species and breed, the done services' revenue by category, service and
 * the pet's size. Each sum comes from a repository's aggregate.
 */
public final class TreeReportGetImpl implements ApiCall<TreeReportGet, ReportNode> {

    /** The products a leaf category of the catalog shows. */
    static final int LEAF_PRODUCTS = 8;

    /** The top categories, and the products of each, top-products shows. */
    static final int TOP_CATEGORIES = 8;

    static final int TOP_PRODUCTS = 5;

    private final ApiContext context;

    private final Repos repos;

    TreeReportGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public ReportNode run(TreeReportGet action) {
        var name = action.name();
        if (name == null) {
            throw new InvalidRequestException("name: the tree");
        }
        var scope = AuxReportScope.of(action.unitId(), action.period(), ReportStructs.DEFAULT_PERIOD, this.context);
        return switch (name) {
        case CATALOG -> catalog(scope);
        case TOP_PRODUCTS -> topProducts(scope);
        case STOCK_VALUE -> stockValue(scope);
        case PETS_BY_SPECIES -> petsBySpecies(scope);
        case SERVICE_REVENUE -> serviceRevenue(scope);
        };
    }

    /** The paid revenue over the category tree, the first products of each leaf. */
    ReportNode catalog(AuxReportScope scope) {
        var categories = AuxCategoryTree.read(this.repos);
        // each category its own "root": the first products of each leaf, summed in the database
        var itself = new LinkedHashMap<Long, Long>();
        categories.all()
                .forEach(category -> itself.put(category.id(), category.id()));
        var products = this.repos.sales()
                .topProductsByCategory(scope.paidSales(), itself, LEAF_PRODUCTS);
        var names = scope.productNames(products.stream()
                .map(each -> each.productId())
                .distinct()
                .toList());
        return categoryTree(categories, _ -> 0L, categoryId -> products.stream()
                .filter(each -> each.categoryId() == categoryId)
                .map(each -> node("p" + each.productId(), ReportNodeKind.PRODUCT, names.getOrDefault(each.productId(),
                        ""), each.revenue(), List.of()))
                .toList());
    }

    /** The top categories by revenue, with their customers, and the first products of each. */
    ReportNode topProducts(AuxReportScope scope) {
        var categories = AuxCategoryTree.read(this.repos);
        var parents = new LinkedHashMap<Long, Long>();
        categories.all()
                .forEach(category -> parents.put(category.id(), categories.parentOf(category)));
        var roots = CategoryRoots.of(parents);
        var sales = this.repos.sales();
        var top = sales.categoryTotals(scope.paidSales(), roots)
                .stream()
                .limit(TOP_CATEGORIES)
                .toList();
        var products = sales.topProductsByCategory(scope.paidSales(), roots, TOP_PRODUCTS);
        var names = scope.productNames(products.stream()
                .map(each -> each.productId())
                .distinct()
                .toList());
        var children = new ArrayList<ReportNode>();
        for (var category : top) {
            var of = categories.of(category.categoryId());
            children.add(new ReportNode("c" + category.categoryId(), ReportNodeKind.CATEGORY,
                    of == null ? "" : of.name(), category
                            .revenue(),
                    category.customers(),
                    products.stream()
                            .filter(each -> each.categoryId() == category.categoryId())
                            .map(each -> node("p" + each.productId(), ReportNodeKind.PRODUCT, names.getOrDefault(each
                                    .productId(), ""), each.revenue(), List.of()))
                            .toList()));
        }
        return new ReportNode("root", ReportNodeKind.ROOT, "", children.stream()
                .mapToLong(ReportNode::value)
                .sum(), null, List.copyOf(children));
    }

    /** The stock's value (the positive quantities times the cost) over the category tree. */
    ReportNode stockValue(AuxReportScope scope) {
        var values = new HashMap<Long, Long>();
        this.repos.stockLevels()
                .valueByCategory(new StockLevelCriteria().withUnitId(unitId -> unitId.in(scope.units())))
                .forEach(each -> values.put(each.categoryId(), each.value()));
        return categoryTree(AuxCategoryTree.read(this.repos), categoryId -> values.getOrDefault(categoryId, 0L),
                null);
    }

    /** The different pets the visits (not cancelled) saw, by species and breed. */
    ReportNode petsBySpecies(AuxReportScope scope) {
        var counts = new HashMap<Long, Long>();
        this.repos.visits()
                .visitedPetsByBreed(scope.visits()
                        .withStatus(status -> status.ne(VisitStatus.CANCELLED)))
                .forEach(each -> counts.put(each.breedId(), each.pets()));
        var breeds = this.repos.breeds()
                .fetch(new BreedCriteria().withProjection(new Breed()
                        .withId(PV.i64)
                        .withSpecies(new Species().withId(PV.str))
                        .withName(PV.str)));
        var children = new ArrayList<ReportNode>();
        for (var species : this.repos.species()
                .fetch(new SpeciesCriteria().withProjection(new Species()
                        .withId(PV.str)
                        .withName(PV.str)))) {
            children.add(node(species.id(), ReportNodeKind.SPECIES, species.name(), 0, breeds.stream()
                    .filter(breed -> breed.species() != null && species.id()
                            .equals(breed.species()
                                    .id()))
                    .map(breed -> node("r" + breed.id(), ReportNodeKind.BREED, breed.name(), counts.getOrDefault(breed
                            .id(), 0L), List.of()))
                    .toList()));
        }
        return prune(node("root", ReportNodeKind.ROOT, "", 0, children));
    }

    /** The done visits' service lines: their price by the pet's size, by category, service and size. */
    ReportNode serviceRevenue(AuxReportScope scope) {
        var services = this.repos.services();
        var all = services.fetch(new ServiceCriteria().withProjection(services.newProjection()));
        var byId = new HashMap<Long, Service>();
        all.forEach(service -> byId.put(service.id(), service));
        var bySize = new HashMap<Long, Map<AnimalSize, Long>>();
        for (var line : this.repos.visits()
                .serviceLines(scope.visits()
                        .withStatus(status -> status.in(VisitStatus.PICKED_UP, VisitStatus.READY)))) {
            var service = byId.get(line.serviceId());
            if (service == null || line.size() == null) {
                continue;
            }
            var cents = service.prices()
                    .stream()
                    .filter(price -> price.size() == line.size())
                    .mapToLong(ServicePrice::cents)
                    .sum();
            bySize.computeIfAbsent(service.id(), _ -> new LinkedHashMap<>())
                    .merge(line.size(), line.lines() * cents, Long::sum);
        }
        var categories = new ArrayList<ReportNode>();
        for (var category : ServiceCategory.values()) {
            categories.add(node(category.name(), ReportNodeKind.SERVICE_CATEGORY, category.name(), 0, all.stream()
                    .filter(service -> service.category() == category)
                    .map(service -> node("s" + service.id(), ReportNodeKind.SERVICE, service.name(), 0, bySize
                            .getOrDefault(service.id(), Map.of())
                            .entrySet()
                            .stream()
                            .map(each -> node("s" + service.id() + "-" + each.getKey()
                                    .name(), ReportNodeKind.SIZE, each.getKey()
                                            .name(),
                                    each.getValue(), List.of()))
                            .toList()))
                    .toList()));
        }
        return prune(node("root", ReportNodeKind.ROOT, "", 0, categories));
    }

    /** The category tree: a leaf's value, or its children (its products). */
    private static ReportNode categoryTree(AuxCategoryTree categories, UnaryOperator<Long> leafValue,
            Function<Long, List<ReportNode>> leafChildren) {
        return prune(node("root", ReportNodeKind.ROOT, "", 0, branch(categories, null, leafValue,
                leafChildren, 0)));
    }

    private static List<ReportNode> branch(AuxCategoryTree categories, Long parentId, UnaryOperator<Long> leafValue,
            Function<Long, List<ReportNode>> leafChildren, int depth) {
        var nodes = new ArrayList<ReportNode>();
        if (depth > 10) {
            return nodes;
        }
        for (var category : categories.all()) {
            if (!Objects.equals(categories.parentOf(category), parentId)) {
                continue;
            }
            var children = branch(categories, category.id(), leafValue, leafChildren, depth + 1);
            var name = Objects.requireNonNullElse(category.name(), "");
            if (!children.isEmpty()) {
                nodes.add(node("c" + category.id(), ReportNodeKind.CATEGORY, name, 0, children));
            } else if (leafChildren != null) {
                nodes.add(node("c" + category.id(), ReportNodeKind.CATEGORY, name, 0, leafChildren.apply(category
                        .id())));
            } else {
                nodes.add(node("c" + category.id(), ReportNodeKind.CATEGORY, name, leafValue.apply(category.id()),
                        List.of()));
            }
        }
        return nodes;
    }

    /** A node of a tree. */
    private static ReportNode node(String id, ReportNodeKind kind, String name, long value, List<ReportNode> children) {
        return new ReportNode(id, kind, name, value, null, children);
    }

    /** The tree with its children by value, those of no value left out, and a node's value its children's sum. */
    private static ReportNode prune(ReportNode node) {
        if (node.children() == null || node.children()
                .isEmpty()) {
            return node;
        }
        var children = new ArrayList<ReportNode>();
        for (var child : node.children()) {
            var pruned = prune(child);
            if (pruned.value() > 0) {
                children.add(pruned);
            }
        }
        children.sort(Comparator.comparing(ReportNode::value)
                .reversed());
        var value = node.value() != null && node.value() > 0 ? node.value()
                : children.stream()
                        .mapToLong(ReportNode::value)
                        .sum();
        return new ReportNode(node.id(), node.kind(), node.name(), value, node.customers(), List.copyOf(children));
    }
}
