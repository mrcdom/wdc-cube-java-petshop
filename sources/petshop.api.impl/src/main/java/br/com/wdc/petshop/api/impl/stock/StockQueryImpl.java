package br.com.wdc.petshop.api.impl.stock;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.repository.RowCap;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.impl.catalog.AuxCategoryTree;
import br.com.wdc.petshop.api.stock.StockQuery;
import br.com.wdc.petshop.api.stock.StockStructs;
import br.com.wdc.petshop.api.stock.StockStructs.StockRow;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.stocklevel.StockLevelCriteria;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;

/** A unit's stock, for any member of the staff: a row per product, by name; the alerts, or a category's, when asked. */
public final class StockQueryImpl implements ApiImpl<StockQuery, List<StockRow>> {

    /** The most products a unit stocks. */
    static final int MOST = 20_000;

    /** The rows a query brings at a time: the repositories' cap. */
    static final int BLOCK = RowCap.MAX_ROWS;

    @Override
    public List<StockRow> run(StockQuery action, ApiContext context) {
        context.requireUser();
        var unitId = UserUnits.chosen(action.unitId(), context, StockStructs.Error.UNIT_NOT_YOURS);
        var ambient = PetshopAmbients.of(context);
        var criteria = new StockLevelCriteria().withUnitId(unitId)
                .withAlert(Boolean.TRUE.equals(action.alert()) ? Boolean.TRUE : null);
        var inCategory = action.categoryId() == null ? null
                : AuxCategoryTree.read(ambient)
                        .withDescendants(action.categoryId());
        var collator = Collator.getInstance(Locale.forLanguageTag(context.language()));
        collator.setStrength(Collator.PRIMARY);
        var repository = StockLevelRepository.BEAN.get()
                .with(ambient);
        criteria.withProjection(AuxStockRows.rowProjection());
        var levels = new ArrayList<StockLevel>();
        for (var offset = 0; offset < MOST; offset += BLOCK) {
            var block = repository.fetch(criteria, offset, BLOCK);
            levels.addAll(block);
            if (block.size() < BLOCK) {
                break;
            }
        }
        return levels.stream()
                .filter(level -> level.product() != null && level.product()
                        .sku() != null)
                .filter(level -> inCategory == null || level.product()
                        .category() != null && inCategory.contains(
                                level.product()
                                        .category()
                                        .id()))
                .map(AuxStockRows::rowOf)
                .sorted(Comparator.comparing(StockRow::productName, collator)
                        .thenComparing(StockRow::productId))
                .toList();
    }
}
