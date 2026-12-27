package br.com.wdc.petshop.domain.stockmovement;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;

/**
 * The stock movements. The product is not a foreign key (it may be deleted): a movement's product may find no row, its
 * key still read from the column. By key; {@code MOST_RECENT_FIRST}: by moment, descending, the same moment by key. An
 * insert takes the sequence's next key. A delete needs a criterion.
 */
public interface StockMovementRepository
        extends Repository<StockMovement, StockMovementCriteria, Long>, AmbientRepository<StockMovementRepository> {

    AtomicReference<StockMovementRepository> BEAN = new AtomicReference<>();

    @Override
    default StockMovement newProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new StockMovement()
                .withId(pv.i64)
                .withProduct(new Product().withId(pv.i64))
                .withUnit(new Unit().withId(pv.i64))
                .withKind(StockMovementKind.IN)
                .withQuantity(pv.i32)
                .withAt(LocalDateTime.MIN)
                .withUser(new User().withId(pv.i64));
    }

    @Override
    default StockMovement fetchById(Long movementId, StockMovement projection) {
        if (movementId == null) {
            return null;
        }
        var found = fetch(new StockMovementCriteria()
                .withMovementId(movementId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}
