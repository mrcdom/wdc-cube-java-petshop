package br.com.wdc.petshop.api.impl.report;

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
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.api.impl.catalog.AuxCategoryTree;
import br.com.wdc.petshop.api.report.ReportStructs;
import br.com.wdc.petshop.api.report.ReportStructs.ReportNode;
import br.com.wdc.petshop.api.report.ReportStructs.ReportNodeKind;
import br.com.wdc.petshop.api.report.TreeReportGet;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.breed.Breed;
import br.com.wdc.petshop.domain.breed.BreedCriteria;
import br.com.wdc.petshop.domain.breed.BreedRepository;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.category.CategoryRoots;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCategory;
import br.com.wdc.petshop.domain.service.ServiceCriteria;
import br.com.wdc.petshop.domain.service.ServicePrice;
import br.com.wdc.petshop.domain.service.ServiceRepository;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.species.SpeciesCriteria;
import br.com.wdc.petshop.domain.species.SpeciesRepository;
import br.com.wdc.petshop.domain.stocklevel.StockLevelCriteria;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.domain.visit.VisitRepository;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/**
 * A report's tree, as the TypeScript pet shop's {@code catalog_reports} and {@code care_reports}: the paid revenue over
 * the category tree (the first products of each leaf), the top categories with their first products, the stock's
 * value over the category tree, the visited pets by species and breed, the done services' revenue by category,
 * service and the pet's size. Each sum comes from a repository's aggregate.
 */
public final class TreeReportGetImpl implements ApiImpl<TreeReportGet, ReportNode> {

    /** The products a leaf category of the catalog shows. */
    static final int LEAF_PRODUCTS = 8;

    /** The top categories, and the products of each, top-products shows. */
    static final int TOP_CATEGORIES = 8;

    static final int TOP_PRODUCTS = 5;

    @Override
    public ReportNode run(TreeReportGet action, ApiContext context) {
        var name = action.name();
        if (name == null) {
            throw new InvalidRequestException("name: the tree");
        }
        var scope = AuxReportScope.of(action.unitId(), action.period(), ReportStructs.DEFAULT_PERIOD, context);
        return switch (name) {
        case CATALOG -> catalog(scope);
        case TOP_PRODUCTS -> topProducts(scope);
        case STOCK_VALUE -> stockValue(scope);
        case PETS_BY_SPECIES -> petsBySpecies(scope);
        case SERVICE_REVENUE -> serviceRevenue(scope);
        };
    }

    /** The paid revenue over the category tree, the first products of each leaf. */
    static ReportNode catalog(AuxReportScope scope) {
        var revenue = new HashMap<Long, Long>();
        SaleRepository.BEAN.get()
                .with(scope.ambient())
                .productTotals(scope.paidSales())
                .forEach(totals -> revenue.merge(totals.productId(), totals.revenue(), Long::sum));
        var products = products(scope);
        var byCategory = new HashMap<Long, List<Long>>();
        for (var id : revenue.keySet()) {
            var product = products.get(id);
            if (product != null && product.category() != null) {
                byCategory.computeIfAbsent(product.category()
                        .id(), _ -> new ArrayList<>())
                        .add(id);
            }
        }
        return categoryTree(AuxCategoryTree.read(scope.ambient()), _ -> 0L, categoryId -> byCategory
                .getOrDefault(categoryId, List.of())
                .stream()
                .sorted(Comparator.comparing(revenue::get)
                        .reversed())
                .limit(LEAF_PRODUCTS)
                .map(id -> node("p" + id, ReportNodeKind.PRODUCT, Objects.requireNonNullElse(products.get(id)
                        .name(), ""), revenue.get(id), List.of()))
                .toList());
    }

    /** The top categories by revenue, with their customers, and the first products of each. */
    static ReportNode topProducts(AuxReportScope scope) {
        var categories = AuxCategoryTree.read(scope.ambient());
        var parents = new LinkedHashMap<Long, Long>();
        categories.all()
                .forEach(category -> parents.put(category.id(), categories.parentOf(category)));
        var roots = CategoryRoots.of(parents);
        var sales = SaleRepository.BEAN.get()
                .with(scope.ambient());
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
            children.add(new ReportNode("c" + category.categoryId(), ReportNodeKind.CATEGORY, of == null ? "" : of.name(), category
                    .revenue(), category.customers(),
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
    static ReportNode stockValue(AuxReportScope scope) {
        var products = products(scope);
        var values = new HashMap<Long, Long>();
        for (var totals : StockLevelRepository.BEAN.get()
                .with(scope.ambient())
                .totalsByProduct(new StockLevelCriteria().unitId()
                        .in(scope.units()))) {
            var product = products.get(totals.productId());
            if (product != null && product.category() != null && product.cost() != null) {
                values.merge(product.category()
                        .id(), totals.positive() * product.cost(), Long::sum);
            }
        }
        return categoryTree(AuxCategoryTree.read(scope.ambient()), categoryId -> values.getOrDefault(categoryId, 0L),
                null);
    }

    /** The different pets the visits (not cancelled) saw, by species and breed. */
    static ReportNode petsBySpecies(AuxReportScope scope) {
        var counts = new HashMap<Long, Long>();
        VisitRepository.BEAN.get()
                .with(scope.ambient())
                .visitedPetsByBreed(scope.visits()
                        .status()
                        .ne(VisitStatus.CANCELLED))
                .forEach(each -> counts.put(each.breedId(), each.pets()));
        var pv = ProjectionValues.INSTANCE;
        var breeds = Blocks.all((offset, limit) -> BreedRepository.BEAN.get()
                .with(scope.ambient())
                .fetch(new BreedCriteria().withProjection(new Breed().withId(pv.i64)
                        .withSpecies(new Species().withId(pv.str))
                        .withName(pv.str)), offset, limit));
        var children = new ArrayList<ReportNode>();
        for (var species : SpeciesRepository.BEAN.get()
                .with(scope.ambient())
                .fetch(new SpeciesCriteria().withProjection(new Species().withId(pv.str)
                        .withName(pv.str)), 0, Blocks.SIZE)) {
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
    static ReportNode serviceRevenue(AuxReportScope scope) {
        var services = ServiceRepository.BEAN.get()
                .with(scope.ambient());
        var all = services.fetch(new ServiceCriteria().withProjection(services.newProjection()), 0,
                Blocks.SIZE);
        var byId = new HashMap<Long, Service>();
        all.forEach(service -> byId.put(service.id(), service));
        var bySize = new HashMap<Long, Map<AnimalSize, Long>>();
        for (var line : VisitRepository.BEAN.get()
                .with(scope.ambient())
                .serviceLines(scope.visits()
                        .status()
                        .in(VisitStatus.PICKED_UP, VisitStatus.READY))) {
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

    /** Every product's name, category and cost, by key. */
    private static Map<Long, Product> products(AuxReportScope scope) {
        var pv = ProjectionValues.INSTANCE;
        var byId = new HashMap<Long, Product>();
        Blocks.all((offset, limit) -> ProductRepository.BEAN.get()
                .with(scope.ambient())
                .fetch(new ProductCriteria().withProjection(new Product().withId(pv.i64)
                        .withName(pv.str)
                        .withCost(pv.i32)
                        .withCategory(new Category().withId(pv.i64))), offset, limit))
                .forEach(product -> byId.put(product.id(), product));
        return byId;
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
