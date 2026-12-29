package br.com.wdc.petshop.api.impl.sale;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.commons.concurrent.ProgressSink;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.Pace;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.cash.AuxCashLookup;
import br.com.wdc.petshop.api.impl.stock.AuxStockMovement;
import br.com.wdc.petshop.api.sale.PaymentAuthorize;
import br.com.wdc.petshop.api.sale.PaymentAuthorize.Authorizing;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.sale.SaleStructs.Payment;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.domain.cashregister.CashRegister;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.sale.PaymentMethod;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleItem;
import br.com.wdc.petshop.domain.sale.SaleItemKind;
import br.com.wdc.petshop.domain.sale.SalePayment;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.stockmovement.StockMovementKind;

/**
 * Pays a draft, as the TypeScript pet shop does, in one transaction: the payments (installments on credit alone, 1 to
 * 12) add up to the total; store credit needs the customer; the unit's register is open today; the stock has every
 * product. The products leave the stock (a movement out each), the store credit goes to the customer's balance, and the
 * sale is paid at the register, now. A card whose amount ends in 13 cents is declined (the demo's issuer): nothing is
 * written. Before it writes, it waits for the demo's issuer (a card a while, anything else a moment), reporting how far
 * the wait got, with nothing written yet; a caller who no longer wants the answer cuts the wait short, and the sale is
 * paid all the same, as the TypeScript pet shop's (pet shop D41).
 */
public final class PaymentAuthorizeImpl implements ApiCall<PaymentAuthorize, SaleDetail> {

    /** The most installments on credit. */
    static final int MAX_INSTALLMENTS = 12;

    /** How often the wait reports, in milliseconds. */
    static final int STEP = 100;

    private final ApiContext context;

    private final Repos repos;

    PaymentAuthorizeImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public SaleDetail run(PaymentAuthorize action) {
        this.context.requireRole(PaymentAuthorize.ROLES);
        var sale = draftOf(action.saleId());
        var payments = paymentsOf(action);
        requireTotal(payments, sale);
        var onAccount = payments.stream()
                .filter(payment -> payment.method() == PaymentMethod.ON_ACCOUNT)
                .mapToInt(SalePayment::amount)
                .sum();
        var customer = customerOf(sale, onAccount);
        var unitId = sale.unit()
                .id();
        var registerId = openRegisterAt(unitId);
        var stock = new AuxStockMovement(this.context);
        requireStock(sale, stock.levelsAt(unitId, productsOf(sale)));
        authorize(payments, action);
        // each move reads its level again: the issuer's wait lies between the check and the moves
        for (var item : sale.items()) {
            if (item.kind() == SaleItemKind.PRODUCT) {
                stock.move(item.refId(), unitId, StockMovementKind.OUT, -item.quantity());
            }
        }
        if (onAccount > 0) {
            this.repos.customers()
                    .update(new Customer()
                            .withId(customer.id())
                            .withBalance(customer.balance() - onAccount), customer, customerBalance());
        }
        var sales = this.repos.sales();
        sales.update(new Sale()
                .withId(sale.id())
                .withStatus(SaleStatus.PAID)
                .withPayments(List.copyOf(payments))
                .withCashRegister(new CashRegister().withId(registerId))
                .withAt(LocalDateTime.now(this.context.clock())
                        .truncatedTo(ChronoUnit.SECONDS)),
                sale, paymentProjection());
        return AuxSaleRows.detailOf(sales.fetchById(sale.id(), AuxSaleRows.detailProjection(sales)));
    }

    /** The sale to pay, with its register: still a draft, with an item at least. */
    private Sale draftOf(Long saleId) {
        var sale = new AuxSaleLookup(this.context).find(saleId, AuxSaleRows.detailProjection(this.repos.sales())
                .withCashRegister(new CashRegister().withId(PV.i64)));
        if (sale.status() != SaleStatus.DRAFT) {
            throw new ApiException(SaleStructs.Error.ALREADY_CLOSED);
        }
        if (sale.items() == null || sale.items()
                .isEmpty()) {
            throw new ApiException(SaleStructs.Error.NO_ITEMS);
        }
        return sale;
    }

    /** The payments sum the sale's total, to the cent. */
    private void requireTotal(List<SalePayment> payments, Sale sale) {
        var paid = payments.stream()
                .mapToInt(SalePayment::amount)
                .sum();
        if (paid != sale.total()) {
            throw new ApiException(SaleStructs.Error.PAYMENT_SUM, Map.of("paid", money(paid), "total", money(sale
                    .total())));
        }
    }

    /** The sale's customer with their balance; {@code null} for none, which a payment on account refuses. */
    private Customer customerOf(Sale sale, int onAccount) {
        var customer = sale.customer() == null || sale.customer()
                .id() == null ? null
                        : this.repos.customers()
                                .fetchById(sale.customer()
                                        .id(), customerBalance());
        if (onAccount > 0 && customer == null) {
            throw new ApiException(SaleStructs.Error.CREDIT_NEEDS_CUSTOMER);
        }
        return customer;
    }

    private static Customer customerBalance() {
        return new Customer()
                .withId(PV.i64)
                .withBalance(PV.i32);
    }

    /** The unit's register open today, which takes the payment. */
    private long openRegisterAt(long unitId) {
        var registerId = new AuxCashLookup(this.context).openRegisterOf(unitId, this.context.today());
        if (registerId == null) {
            throw new ApiException(SaleStructs.Error.REGISTER_CLOSED);
        }
        return registerId;
    }

    private static List<Long> productsOf(Sale sale) {
        return sale.items()
                .stream()
                .filter(item -> item.kind() == SaleItemKind.PRODUCT)
                .map(SaleItem::refId)
                .toList();
    }

    /**
     * The demo's issuer: it takes its time (a card the longest, reported as it goes), and declines a card whose amount
     * ends in 13 cents, before anything is written.
     */
    private void authorize(List<SalePayment> payments, PaymentAuthorize action) {
        awaitIssuer(payments.stream()
                .anyMatch(PaymentAuthorizeImpl::byCard), this.context.progress(action));
        if (payments.stream()
                .anyMatch(payment -> byCard(payment) && payment.amount() % 100 == 13)) {
            throw new ApiException(SaleStructs.Error.CARD_DECLINED);
        }
    }

    /** What a payment writes on the sale: its status, its payments, the register and the moment. */
    private static Sale paymentProjection() {
        return new Sale()
                .withStatus(SaleStatus.DRAFT)
                .withPayments(PV.singletonList(new SalePayment()
                        .withMethod(PaymentMethod.CASH)
                        .withAmount(PV.i32)
                        .withInstallments(PV.i32), null))
                .withCashRegister(new CashRegister().withId(PV.i64))
                .withAt(LocalDateTime.MIN);
    }

    /** The payments asked: one at least. */
    private static List<SalePayment> paymentsOf(PaymentAuthorize action) {
        var asked = action.payments() == null || action.payments()
                .payments() == null ? List.<Payment>of()
                        : action.payments()
                                .payments();
        var payments = new ArrayList<SalePayment>();
        for (var payment : asked) {
            payments.add(paymentOf(payment));
        }
        if (payments.isEmpty()) {
            throw new ApiException(SaleStructs.Error.PAYMENT_REQUIRED);
        }
        return payments;
    }

    /**
     * A payment: a method, at least a cent, 1 to {@value #MAX_INSTALLMENTS} installments (on credit alone, more than
     * one).
     */
    private static SalePayment paymentOf(Payment payment) {
        if (payment.method() == null) {
            throw new InvalidRequestException("method: one of " + List.of(SaleStructs.PaymentMethod.values()));
        }
        var method = Codes.as(PaymentMethod.class, payment.method());
        var amount = payment.amount();
        if (amount == null || amount < 1) {
            throw new InvalidRequestException("amount: at least 1 cent");
        }
        var installments = payment.installments() == null ? 1 : payment.installments();
        if (installments < 1 || installments > MAX_INSTALLMENTS) {
            throw new InvalidRequestException("installments: 1 to " + MAX_INSTALLMENTS);
        }
        if (installments > 1 && method != PaymentMethod.CREDIT) {
            throw new ApiException(SaleStructs.Error.INSTALLMENTS_CREDIT);
        }
        return new SalePayment()
                .withMethod(method)
                .withAmount(amount)
                .withInstallments(installments);
    }

    /** The unit's stock ({@code levels}, by product) has every product of the sale, as many as it takes. */
    private static void requireStock(Sale sale, Map<Long, StockLevel> levels) {
        for (var item : sale.items()) {
            if (item.kind() == SaleItemKind.PRODUCT) {
                var level = levels.get(item.refId());
                var available = level == null ? 0 : level.quantity();
                if (available < item.quantity()) {
                    throw new ApiException(SaleStructs.Error.STOCK_SHORT, Map.of("item", AuxSaleRows.nameOf(item),
                            "quantity", String.valueOf(available)));
                }
            }
        }
    }

    /** Whether a payment goes through the card's issuer: credit or debit. */
    private static boolean byCard(SalePayment payment) {
        return payment.method() == PaymentMethod.CREDIT || payment.method() == PaymentMethod.DEBIT;
    }

    /** The demo's issuer: a card takes 1.8 to 3.5 seconds, anything else half a second, at the demo's pace. */
    private static void awaitIssuer(boolean card, ProgressSink<Authorizing> progress) {
        var duration = Pace.millis(card ? 1800 + ThreadLocalRandom.current()
                .nextInt(1700) : 500);
        try {
            for (var elapsed = 0L; elapsed < duration && progress.wanted(); elapsed += STEP) {
                progress.report(new Authorizing((int) (100 * elapsed / duration)));
                Thread.sleep(Math.min(STEP, duration - elapsed));
            }
        } catch (InterruptedException _) {
            Thread.currentThread()
                    .interrupt();
        }
        progress.report(new Authorizing(100));
    }

    /** An amount in reais, in the request's language: the text of an error's param. */
    private String money(int cents) {
        var format = NumberFormat.getCurrencyInstance(Locale.forLanguageTag(this.context.language()));
        format.setCurrency(Currency.getInstance("BRL"));
        return format.format(cents / 100.0);
    }
}
