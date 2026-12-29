package br.com.wdc.petshop.api.impl.catalog;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.unit.UnitRepository;

/**
 * A product's registration written: a new one gets its SKU from its key and no stock at every unit; a change writes the
 * fields that changed, the SKU kept.
 */
final class AuxProductRegistration {

    /** A new product's minimum at each unit. */
    static final int NEW_MINIMUM = 2;

    private final ProductRepository products;

    private final StockLevelRepository levels;

    AuxProductRegistration(PetshopAmbient ambient) {
        this.products = ProductRepository.BEAN.get()
                .with(ambient);
        this.levels = StockLevelRepository.BEAN.get()
                .with(ambient);
    }

    /** A new product: its SKU from its key, no stock at every unit; its key. */
    long insert(Product product) {
        this.products.insert(product.withSku(""));
        var id = product.id();
        this.products.update(new Product().withId(id)
                .withSku("PC-%05d".formatted(id)),
                new Product().withId(id)
                        .withSku(""),
                new Product().withId(ProjectionValues.INSTANCE.i64)
                        .withSku(ProjectionValues.INSTANCE.str));
        var units = new UnitCriteria().withProjection(new Unit().withId(ProjectionValues.INSTANCE.i64));
        for (var unit : Blocks.all((offset, limit) -> UnitRepository.BEAN.get()
                .fetch(units, offset, limit))) {
            this.levels.insert(new StockLevel().withProduct(new Product().withId(id))
                    .withUnit(new Unit().withId(unit.id()))
                    .withQuantity(0)
                    .withMinimum(NEW_MINIMUM)
                    .withBatch(""));
        }
        return id;
    }

    /** The fields that changed; the SKU stays. */
    void update(Product current, Product next) {
        this.products.update(next.withId(current.id())
                .withSku(current.sku()), current, AuxProductRows.recordProjection());
    }
}
