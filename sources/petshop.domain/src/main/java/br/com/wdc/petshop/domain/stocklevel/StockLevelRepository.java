package br.com.wdc.petshop.domain.stocklevel;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.unit.Unit;

/**
 * The stock levels: one per product in each unit (key: product and unit, both required by a write). Without ordering,
 * by product, then unit. An insert writes every column (quantity and minimum 0, batch empty when absent); an update
 * the projected fields that changed. Every write keeps the product's sums ({@code STOCK_TOTAL},
 * {@code MINIMUM_TOTAL}) in the same transaction. A delete needs a criterion.
 */
public interface StockLevelRepository
        extends Repository<StockLevel, StockLevelCriteria, StockLevelKey>, AmbientRepository<StockLevelRepository> {

    AtomicReference<StockLevelRepository> BEAN = new AtomicReference<>();

    /** How many each criteria picks, in their order, in one query. */
    List<Integer> countEach(List<StockLevelCriteria> criteria);

    /** The sums of the levels each criteria picks, in their order, in one query; the projection and the order ignored. */
    List<StockSums> sumsEach(List<StockLevelCriteria> criteria);

    /**
     * The sums of the levels the criteria picks, by the name {@code field} reads ({@code CATEGORY_NAME} or
     * {@code SUPPLIER_NAME}; empty for none), only of the {@code names} asked: the groups of a page. In one query.
     */
    List<StockNamedSums> sumsByName(StockLevelCriteria criteria, StockLevelCriteria.Field field, Collection<String> names);

    @Override
    default StockLevel newProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new StockLevel()
                .withProduct(new Product().withId(pv.i64))
                .withUnit(new Unit().withId(pv.i64))
                .withQuantity(pv.i32)
                .withMinimum(pv.i32)
                .withBatch(pv.str)
                .withExpires(LocalDate.MIN);
    }

    @Override
    default StockLevel fetchById(StockLevelKey key, StockLevel projection) {
        if (key == null) {
            return null;
        }
        var found = fetch(new StockLevelCriteria()
                .withProductId(key.productId())
                .withUnitId(key.unitId())
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }

    /**
     * The sums of the levels that match, one entry per product, by product: the catalog's rows and the stock value
     * report. Without the row cap (one entry per product); the projection and the order are ignored.
     */
    List<StockTotals> totalsByProduct(StockLevelCriteria criteria);

    /**
     * The value of the levels that match, by their product's category (a product with no cost or category left out), by
     * category: the stock value report. Without the row cap (one entry per category).
     */
    List<StockCategoryValue> valueByCategory(StockLevelCriteria criteria);
}
