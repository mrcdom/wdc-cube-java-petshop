package br.com.wdc.petshop.api.impl.sale;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.stock.StockMoves;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.api.sale.SaleUpdate;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.sale.PaymentMethod;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleItemKind;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.stockmovement.StockMovementKind;

/**
 * Changes a sale: cancels it. A paid sale is refunded by a manager alone: its products go back to the stock of its
 * unit (a movement in each) and its store credit back to the customer's balance. (The draft's items and customer, the
 * point of sale's, come with it.)
 */
public final class SaleUpdateImpl implements ApiImpl<SaleUpdate, SaleDetail> {

    @Override
    public SaleDetail run(SaleUpdate action, ApiContext context) {
        var user = context.requireRole(SaleUpdate.ROLES);
        var ambient = PetshopAmbients.of(context);
        var sales = SaleRepository.BEAN.get()
                .with(ambient);
        var sale = SaleRows.find(sales, action.saleId(), SaleRows.detailProjection(sales), context);
        var changes = action.changes();
        if (changes == null || !"CANCELLED".equals(changes.status())) {
            throw new InvalidRequestException("status: CANCELLED");
        }
        if (sale.status() == SaleStatus.CANCELLED) {
            throw new ApiException(SaleStructs.Error.ALREADY_CANCELLED);
        }
        if (sale.status() == SaleStatus.PAID) {
            if (user.roles()
                    .stream()
                    .noneMatch(SaleStructs.REFUNDERS::contains)) {
                throw new ApiException(SaleStructs.Error.CANCEL_MANAGER_ONLY);
            }
            for (var item : sale.items()) {
                if (item.kind() == SaleItemKind.PRODUCT) {
                    StockMoves.move(item.refId(), sale.unit()
                            .id(), StockMovementKind.IN, item.quantity(), context, ambient);
                }
            }
            var onAccount = sale.payments()
                    .stream()
                    .filter(payment -> payment.method() == PaymentMethod.ON_ACCOUNT)
                    .mapToInt(payment -> payment.amount())
                    .sum();
            if (onAccount > 0 && sale.customer() != null && sale.customer()
                    .id() != null) {
                var customers = CustomerRepository.BEAN.get()
                        .with(ambient);
                var pv = ProjectionValues.INSTANCE;
                var balance = new Customer().withId(pv.i64)
                        .withBalance(pv.i32);
                var customer = customers.fetchById(sale.customer()
                        .id(), balance);
                if (customer != null) {
                    customers.update(new Customer().withId(customer.id())
                            .withBalance(customer.balance() + onAccount), customer, balance);
                }
            }
        }
        sales.update(new Sale().withId(sale.id())
                .withStatus(SaleStatus.CANCELLED), sale, new Sale().withStatus(SaleStatus.DRAFT));
        return SaleRows.detailOf(sales.fetchById(sale.id(), SaleRows.detailProjection(sales)));
    }
}
