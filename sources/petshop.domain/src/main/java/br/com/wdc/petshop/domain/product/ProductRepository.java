package br.com.wdc.petshop.domain.product;

import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.supplier.Supplier;

/**
 * The products. The name and the line are translated. The tags are owned: an insert writes them, an update rewrites
 * them when projected and changed, a delete takes them along. The stock levels are a relation the stock writes; the
 * stock and the minimum are derived (read-only), summed over the ambient's stock unit (none: every unit). A delete
 * needs a criterion, and keeps a product that still has stock levels.
 */
public interface ProductRepository
        extends Repository<Product, ProductCriteria, Long>, AmbientRepository<ProductRepository> {

    AtomicReference<ProductRepository> BEAN = new AtomicReference<>();

    @Override
    default Product newProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new Product()
                .withId(pv.i64)
                .withSku(pv.str)
                .withEan(pv.str)
                .withName(pv.str)
                .withLine(pv.str)
                .withCategory(new Category().withId(pv.i64))
                .withPrice(pv.i32)
                .withCost(pv.i32)
                .withSupplier(new Supplier().withId(pv.i64))
                .withActive(pv.bool);
    }

    @Override
    default Product fetchById(Long productId, Product projection) {
        if (productId == null) {
            return null;
        }
        var found = fetch(new ProductCriteria()
                .withProductId(productId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}
