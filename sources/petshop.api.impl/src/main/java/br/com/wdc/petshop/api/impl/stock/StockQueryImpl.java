package br.com.wdc.petshop.api.impl.stock;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.impl.catalog.AuxCategoryTree;
import br.com.wdc.petshop.api.stock.StockQuery;
import br.com.wdc.petshop.api.stock.StockQuery.StockGroup;
import br.com.wdc.petshop.api.stock.StockQuery.StockPage;
import br.com.wdc.petshop.api.stock.StockStructs;
import br.com.wdc.petshop.api.stock.StockStructs.StockGrouping;
import br.com.wdc.petshop.api.stock.StockStructs.StockRow;
import br.com.wdc.petshop.api.stock.StockStructs.StockSort;
import br.com.wdc.petshop.domain.stocklevel.StockLevelCriteria;
import br.com.wdc.petshop.domain.stocklevel.StockLevelCriteria.Field;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.domain.stocklevel.StockNamedSums;
import br.com.wdc.petshop.domain.stocklevel.StockSums;

/**
 * A page of a unit's stock, for any member of the staff: the rows the filters pick, grouped and in the order asked,
 * all in the query; the sums of the rows listed and of the unit in one query, the groups' of the page in another.
 */
public final class StockQueryImpl implements ApiCall<StockQuery, StockPage> {

    private final ApiContext context;

    private final Repos repos;

    StockQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public StockPage run(StockQuery action) {
        this.context.requireUser();
        var unitId = UserUnits.chosen(action.unitId(), this.context, StockStructs.Error.UNIT_NOT_YOURS);
        var levels = this.repos.stockLevels();
        Set<Long> inCategory = action.categoryId() == null ? null
                : AuxCategoryTree.read(this.repos)
                        .withDescendants(action.categoryId());
        Supplier<StockLevelCriteria> listed = () -> {
            var criteria = new StockLevelCriteria()
                    .withUnitId(unitId)
                    .withAlert(Boolean.TRUE.equals(action.alert()) ? Boolean.TRUE : null)
                    .withSearch(action.search());
            return inCategory == null ? criteria : criteria.withCategoryId(categoryId -> categoryId.in(inCategory));
        };
        var sums = levels.sumsEach(List.of(listed.get(), new StockLevelCriteria().withUnitId(unitId)));
        var groupBy = nameOf(action.group());
        // past the last page, the last
        var asked = Objects.requireNonNullElse(action.page(), 0);
        var size = Objects.requireNonNullElse(action.size(), StockQuery.DEFAULT_SIZE);
        var page = levels.fetchPage(listed.get()
                .withOrderBy(orderOf(groupBy, action.sort()))
                .withProjection(AuxStockRows.rowProjection()), asked, size);
        var rows = page.items()
                .stream()
                .map(AuxStockRows::rowOf)
                .toList();
        var groups = groupsOf(levels, listed.get(), groupBy, rows);
        var listedSums = sumsOf(sums.get(0));
        return new StockPage(rows, page.page(), page.totalPages(), listedSums, groups, sumsOf(sums.get(1)));
    }

    /** The name a grouping groups by; {@code null}: none. */
    private static Field nameOf(StockGrouping group) {
        if (group == null) {
            return null;
        }
        return switch (group) {
        case CATEGORY -> Field.CATEGORY_NAME;
        case SUPPLIER -> Field.SUPPLIER_NAME;
        };
    }

    /**
     * The group's name first, then the order asked (the contract refused a term that does not read), by name when
     * none.
     */
    static List<SortTerm<Field>> orderOf(Field groupBy, List<SortTerm<StockSort>> sort) {
        var order = new ArrayList<SortTerm<Field>>();
        if (groupBy != null) {
            order.add(SortTerm.asc(groupBy));
        }
        var asked = SortTerm.as(sort, Field.class);
        order.addAll(asked.isEmpty() ? List.of(SortTerm.asc(Field.PRODUCT_NAME)) : asked);
        return order;
    }

    /** The groups of the page's rows, in their order, each with the sums of all its rows listed. */
    private static List<StockGroup> groupsOf(StockLevelRepository levels, StockLevelCriteria listed, Field groupBy,
            List<StockRow> rows) {
        if (groupBy == null || rows.isEmpty()) {
            return List.of();
        }
        var names = new LinkedHashSet<String>();
        rows.forEach(row -> names.add(groupBy == Field.CATEGORY_NAME ? row.categoryName() : row.supplierName()));
        var sums = levels.sumsByName(listed, groupBy, names)
                .stream()
                .collect(Collectors.toMap(StockNamedSums::name, StockNamedSums::sums));
        return names.stream()
                .map(name -> new StockGroup(name, sumsOf(sums.getOrDefault(name, StockSums.NONE))))
                .toList();
    }

    private static StockQuery.StockSums sumsOf(StockSums sums) {
        return new StockQuery.StockSums(sums.count(), sums.quantity(), sums.shortage(), sums.value(), sums.alerts(),
                sums.outOfStock());
    }
}
