package br.com.wdc.petshop.api.impl.sale;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.security.SecurityContext;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.stock.AuxStockMovement;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.api.sale.SaleUpdate;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.domain.customer.Customer;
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
public final class SaleUpdateImpl implements ApiCall<SaleUpdate, SaleDetail> {

    private final ApiContext context;

    /** Who calls: checked before the transaction opens. */
    private final SecurityContext user;

    private final Repos repos;

    SaleUpdateImpl(ApiContext context) {
        this.user = context.requireRole(SaleUpdate.ROLES);
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public SaleDetail run(SaleUpdate action) {
        var sales = this.repos.sales();
        var sale = new AuxSaleLookup(this.context).find(action.saleId(), AuxSaleRows.detailProjection(sales));
        var changes = action.changes();
        if (changes == null || changes.status() == null && changes.items() == null && changes.customer() == null) {
            throw new InvalidRequestException("changes: the status, the items or the customer");
        }
        if (changes.status() != null) {
            if (changes.status() != SaleStructs.SaleStatus.CANCELLED) {
                throw new InvalidRequestException("status: CANCELLED");
            }
            return cancel(sale, sales);
        }
        if (sale.status() != SaleStatus.DRAFT) {
            throw new ApiException(SaleStructs.Error.DRAFT_ONLY);
        }
        var items = changes.items() == null ? sale.items()
                : new AuxSaleFieldsReader(this.repos).itemsOf(changes.items(), sale.items());
        var customer = sale.customer();
        if (changes.customer() != null) {
            var customerId = new AuxSaleFieldsReader(this.repos).customerOf(changes.customer()
                    .id());
            customer = customerId == null ? null : new Customer().withId(customerId);
        }
        sales.update(new Sale()
                .withId(sale.id())
                .withItems(items.stream()
                        .map(item -> new SaleItem()
                                .withKind(item.kind())
                                .withRefId(item.refId())
                                .withQuantity(item.quantity())
                                .withPrice(item.price())
                                .withDiscount(item.discount()))
                        .toList())
                .withCustomer(customer)
                .withTotal(AuxSaleFieldsReader.totalOf(items)), sale,
                changeProjection());
        return AuxSaleRows.detailOf(sales.fetchById(sale.id(), AuxSaleRows.detailProjection(sales)));
    }

    /** What a sale's change writes: its items, its customer and its total. */
    private static Sale changeProjection() {
        return new Sale()
                .withItems(PV.singletonList(new SaleItem()
                        .withKind(SaleItemKind.PRODUCT)
                        .withRefId(PV.i64)
                        .withQuantity(PV.i32)
                        .withPrice(PV.i32)
                        .withDiscount(PV.i32), null))
                .withCustomer(new Customer().withId(PV.i64))
                .withTotal(PV.i32);
    }

    /** Cancels: a draft discarded; a paid sale refunded, by a manager alone. */
    private SaleDetail cancel(Sale sale, SaleRepository sales) {
        if (sale.status() == SaleStatus.CANCELLED) {
            throw new ApiException(SaleStructs.Error.ALREADY_CANCELLED);
        }
        if (sale.status() == SaleStatus.PAID) {
            if (!Profile.holds(this.user.roles(), SaleStructs.REFUNDERS)) {
                throw new ApiException(SaleStructs.Error.CANCEL_MANAGER_ONLY);
            }
            for (var item : sale.items()) {
                if (item.kind() == SaleItemKind.PRODUCT) {
                    new AuxStockMovement(this.context).move(item.refId(), sale.unit()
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
                var customers = this.repos.customers();
                var balance = new Customer()
                        .withId(PV.i64)
                        .withBalance(PV.i32);
                var customer = customers.fetchById(sale.customer()
                        .id(), balance);
                if (customer != null) {
                    customers.update(new Customer()
                            .withId(customer.id())
                            .withBalance(customer.balance() + onAccount), customer, balance);
                }
            }
        }
        sales.update(new Sale()
                .withId(sale.id())
                .withStatus(SaleStatus.CANCELLED), sale, new Sale().withStatus(SaleStatus.DRAFT));
        return AuxSaleRows.detailOf(sales.fetchById(sale.id(), AuxSaleRows.detailProjection(sales)));
    }
}
