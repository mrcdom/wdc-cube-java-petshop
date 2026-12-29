package br.com.wdc.petshop.api.impl.sale;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.security.SecurityContext;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.stock.AuxStockMovement;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.api.sale.SaleUpdate;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.sale.PaymentMethod;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleItem;
import br.com.wdc.petshop.domain.sale.SaleItemKind;
import br.com.wdc.petshop.domain.sale.SalePayment;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.stockmovement.StockMovementKind;

/**
 * Changes a sale: a draft's items (at the catalog's price) and customer, or cancels it. A paid sale is refunded by a
 * manager alone: its products go back to the stock of its unit (a movement in each) and its store credit back to the
 * customer's balance.
 */
public final class SaleUpdateImpl implements ApiImpl<SaleUpdate, SaleDetail> {

    @Override
    public SaleDetail run(SaleUpdate action, ApiContext context) {
        var user = context.requireRole(SaleUpdate.ROLES);
        var ambient = PetshopAmbients.of(context);
        var sales = SaleRepository.BEAN.get()
                .with(ambient);
        var sale = new AuxSaleLookup(context).find(action.saleId(), AuxSaleRows.detailProjection(sales));
        var changes = action.changes();
        if (changes == null || changes.status() == null && changes.items() == null && changes.customer() == null) {
            throw new InvalidRequestException("changes: the status, the items or the customer");
        }
        if (changes.status() != null) {
            if (changes.status() != SaleStructs.SaleStatus.CANCELLED) {
                throw new InvalidRequestException("status: CANCELLED");
            }
            return cancel(sale, user, sales, context, ambient);
        }
        if (sale.status() != SaleStatus.DRAFT) {
            throw new ApiException(SaleStructs.Error.DRAFT_ONLY);
        }
        var items = changes.items() == null ? sale.items()
                : new AuxSaleFieldsReader(ambient).itemsOf(changes.items(), sale.items());
        var customer = sale.customer();
        if (changes.customer() != null) {
            var customerId = new AuxSaleFieldsReader(ambient).customerOf(changes.customer()
                    .id());
            customer = customerId == null ? null : new Customer().withId(customerId);
        }
        var pv = ProjectionValues.INSTANCE;
        sales.update(new Sale().withId(sale.id())
                .withItems(items.stream()
                        .map(item -> new SaleItem().withKind(item.kind())
                                .withRefId(item.refId())
                                .withQuantity(item.quantity())
                                .withPrice(item.price())
                                .withDiscount(item.discount()))
                        .toList())
                .withCustomer(customer)
                .withTotal(AuxSaleFieldsReader.totalOf(items)), sale,
                new Sale().withItems(pv.singletonList(new SaleItem()
                        .withKind(SaleItemKind.PRODUCT)
                        .withRefId(pv.i64)
                        .withQuantity(pv.i32)
                        .withPrice(pv.i32)
                        .withDiscount(pv.i32), null))
                        .withCustomer(new Customer().withId(pv.i64))
                        .withTotal(pv.i32));
        return AuxSaleRows.detailOf(sales.fetchById(sale.id(), AuxSaleRows.detailProjection(sales)));
    }

    /** Cancels: a draft discarded; a paid sale refunded, by a manager alone. */
    private static SaleDetail cancel(Sale sale, SecurityContext user, SaleRepository sales, ApiContext context,
            PetshopAmbient ambient) {
        if (sale.status() == SaleStatus.CANCELLED) {
            throw new ApiException(SaleStructs.Error.ALREADY_CANCELLED);
        }
        if (sale.status() == SaleStatus.PAID) {
            if (!Profile.holds(user.roles(), SaleStructs.REFUNDERS)) {
                throw new ApiException(SaleStructs.Error.CANCEL_MANAGER_ONLY);
            }
            for (var item : sale.items()) {
                if (item.kind() == SaleItemKind.PRODUCT) {
                    new AuxStockMovement(context).move(item.refId(), sale.unit()
                            .id(), StockMovementKind.IN, item.quantity());
                }
            }
            var onAccount = sale.payments()
                    .stream()
                    .filter(payment -> payment.method() == PaymentMethod.ON_ACCOUNT)
                    .mapToInt(SalePayment::amount)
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
        return AuxSaleRows.detailOf(sales.fetchById(sale.id(), AuxSaleRows.detailProjection(sales)));
    }
}
