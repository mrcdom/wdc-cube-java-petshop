package br.com.wdc.petshop.domain.sale;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;
import br.com.wdc.petshop.domain.cashregister.CashRegister;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;

/**
 * The sales. The items and the payments are owned: an insert writes them, an update rewrites a list when it is
 * projected and changed, a delete takes them along. The item count is derived (read-only). By key;
 * {@code MOST_RECENT_FIRST}: by moment, descending. A delete needs a criterion.
 *
 * <p>
 * The aggregates are the reports' and the dashboard's reads: one statement each over the sales the criteria match
 * (its projection and order aside), without the row cap (one entry per group).
 * </p>
 */
public interface SaleRepository extends Repository<Sale, SaleCriteria, Long>, AmbientRepository<SaleRepository> {

    AtomicReference<SaleRepository> BEAN = new AtomicReference<>();

    @Override
    default Sale newProjection() {
        return new Sale()
                .withId(PV.i64)
                .withUnit(new Unit().withId(PV.i64))
                .withCashRegister(new CashRegister().withId(PV.i64))
                .withSeller(new User().withId(PV.i64))
                .withCustomer(new Customer().withId(PV.i64))
                .withStatus(SaleStatus.DRAFT)
                .withTotal(PV.i32)
                .withAt(LocalDateTime.MIN);
    }

    /**
     * A sale's row (the list, the export): the fields, the names of the unit, the seller and the customer, the
     * payments and the item count.
     */
    default Sale rowProjection() {
        return newProjection()
                .withUnit(new Unit()
                        .withId(PV.i64)
                        .withName(PV.str))
                .withSeller(new User()
                        .withId(PV.i64)
                        .withName(PV.str))
                .withCustomer(new Customer()
                        .withId(PV.i64)
                        .withName(PV.str))
                .withPayments(PV.singletonList(new SalePayment()
                        .withMethod(PaymentMethod.CASH)
                        .withAmount(PV.i32)
                        .withInstallments(PV.i32), null))
                .withItemCount(PV.i32);
    }

    @Override
    default Sale fetchById(Long saleId, Sale projection) {
        if (saleId == null) {
            return null;
        }
        var found = fetch(new SaleCriteria()
                .withSaleId(saleId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }

    /** The sales per day, unit and seller, by day, unit and seller. */
    List<SaleDayTotals> totalsByDay(SaleCriteria criteria);

    /** The payments per method, by method. */
    List<SalePaymentTotals> paymentTotals(SaleCriteria criteria);

    /**
     * The product items per unit and product, by unit, then the product's first line in the unit. A product without
     * its row still counts.
     */
    List<SaleProductTotals> productTotals(SaleCriteria criteria);

    /**
     * The product items per top category of the product ({@code roots}: each category's top one,
     * {@code CategoryRoots}); the most revenue first, then by category. The items of a product no longer there, or of
     * a category {@code roots} does not have, are left out.
     */
    List<SaleCategoryTotals> categoryTotals(SaleCriteria criteria, Map<Long, Long> roots);

    /**
     * The first {@code perCategory} products of each top category by revenue, then by key: by category, then the most
     * revenue first, then by product.
     */
    List<SaleCategoryProductTotals> topProductsByCategory(SaleCriteria criteria, Map<Long, Long> roots,
            int perCategory);
}
