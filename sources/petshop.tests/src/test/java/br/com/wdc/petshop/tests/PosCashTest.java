package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.List;

import br.com.wdc.framework.cube.ConfirmScope;
import br.com.wdc.petshop.api.cash.CashRegisterCreate;
import br.com.wdc.petshop.api.cash.CashRegisterCreate.NewRegister;
import br.com.wdc.petshop.api.cash.CashRegisterQuery;
import br.com.wdc.petshop.api.cash.CashStructs.CashMovementKind;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.api.impl.Pace;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.sale.SaleCreate;
import br.com.wdc.petshop.api.sale.SaleCreate.NewSale;
import br.com.wdc.petshop.api.sale.SaleGet;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleItemInput;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleItemKind;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.api.sale.SaleUpdate;
import br.com.wdc.petshop.api.sale.SaleUpdate.SaleChanges;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashScope;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashScope.RegisterStatus;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.closing.CashClosingKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.closing.CashClosingScope;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.withdrawal.CashWithdrawalScope;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.PosKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.PosScope;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.payment.PosPaymentKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.payment.PosPaymentScope;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.receipt.PosReceiptKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.receipt.PosReceiptScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * The point of sale, its payment and receipt, and the cash register's day, on a test host over a server of their own.
 */
public class PosCashTest {

    private static TestServer server;

    private PetshopTestApplication app;

    @BeforeClass
    public static void startServer() throws Exception {
        server = new TestServer();
        Pace.set(0);
    }

    @AfterClass
    public static void stopServer() throws Exception {
        Pace.set(1);
        server.close();
    }

    @Before
    public void start() {
        this.app = new PetshopTestApplication();
    }

    @After
    public void stop() {
        this.app.release();
    }

    // :: The point of sale

    @Test
    public void aSale_fromTheSearch_toTheReceipt() throws Exception {
        signIn("elisa");
        ensureRegister(3L);
        var product = product(3L);
        this.app.flip("pos");
        assertSame(PosKeys.PLACE, this.app.lastPlace());
        var pos = pos();
        assertFalse("the services' shortcuts", pos.shortcuts.get()
                .isEmpty());
        assertNull(pos.sale.get());
        assertFalse(pos.canCheckout.get());

        pos.onSearch.run(product.sku());
        assertEquals(product.sku(), pos.searched.get());
        var entries = this.app.host.history()
                .entries()
                .size();
        pos.onAddHit.run("p" + product.id());
        var saleId = pos.sale.get();
        assertNotNull("the draft, with its first item", saleId);
        assertEquals("pos?pv-sale=" + saleId, address());
        assertEquals("written over the empty cart's entry", entries, this.app.host.history()
                .entries()
                .size());
        assertEquals(1, pos.lines.get()
                .size());
        pos.onAddHit.run("p" + product.id());
        assertEquals("a product already there: one more", Integer.valueOf(2), pos.lines.get()
                .get(0).quantity);

        var line = pos.lines.get()
                .get(0);
        pos.onEditLine.run(line.key, 2, line.price * 2 + 1);
        assertNotNull("a discount over the item", pos.notice.get());
        pos.onEditLine.run(line.key, 2, 100);
        assertEquals(Integer.valueOf(product.price() * 2 - 100), pos.total.get());

        var shortcut = pos.shortcuts.get()
                .get(0);
        pos.onSize.run(AnimalSize.XL);
        var xl = pos.shortcuts.get()
                .get(0).price;
        pos.onAddShortcut.run(shortcut.refId);
        assertEquals(2, pos.lines.get()
                .size());
        assertEquals("the service at the size chosen", xl, pos.lines.get()
                .get(1).price);
        pos.onRemoveLine.run("1");
        assertEquals(1, pos.lines.get()
                .size());
        assertTrue(pos.canCheckout.get());

        pos.onCheckout.run();
        assertSame(PosPaymentKeys.PLACE, this.app.lastPlace());
        var payment = (PosPaymentScope) this.app.getRootScope().modal.get();
        assertEquals(pos.total.get(), payment.total.get());
        assertNotNull("no method yet", payment.blocker.get());
        payment.onMethod.run(PaymentMethod.CASH);
        assertEquals("pos-payment?pv-sale=" + saleId + "&pg-method=cash", address());
        payment.received.input("1,00");
        assertFalse("less than the total", payment.canConfirm.get());
        payment.received.input("100000,00");
        assertTrue(payment.canConfirm.get());

        this.app.host.hold();
        payment.onConfirm.run();
        assertTrue("the issuer's wait shows", payment.authorizing.get());
        this.app.host.runAllHeld();
        assertSame(PosReceiptKeys.PLACE, this.app.lastPlace());
        assertEquals("pos-receipt?pz-sale=" + saleId, address());
        var receipt = (PosReceiptScope) this.app.getRootScope().modal.get();
        assertTrue(receipt.html.get()
                .startsWith("<!doctype html>"));
        assertNull("the cart is empty: the sale left it", pos.sale.get());
        assertTrue(pos.lines.get()
                .isEmpty());
        assertEquals(SaleStatus.PAID, this.app.actions()
                .run(new SaleGet().withSaleId(saleId))
                .sale()
                .sale()
                .status());

        receipt.onClose.run();
        assertSame(PosKeys.PLACE, this.app.lastPlace());
        assertEquals("pos", address());
        assertNull(this.app.getRootScope().modal.get());
    }

    @Test
    public void aCardDeclined_staysInThePayment_andTheCartAsItWas() throws Exception {
        signIn("elisa");
        ensureRegister(3L);
        var product = product(3L);
        var actions = this.app.actions();
        var saleId = actions.run(new SaleCreate().withSale(new NewSale(3L, null)))
                .sale()
                .sale()
                .id();
        var discount = (product.price() % 100 - 13 + 100) % 100;
        actions.run(new SaleUpdate()
                .withSaleId(saleId)
                .withChanges(
                        new SaleChanges(null, List.of(new SaleItemInput(SaleItemKind.PRODUCT, product.id(), 1, discount,
                                null)), null)));
        this.app.flip("pos?pv-sale=" + saleId);
        assertEquals(1, pos().lines.get()
                .size());
        pos().onCheckout.run();
        var payment = (PosPaymentScope) this.app.getRootScope().modal.get();
        payment.onMethod.run(PaymentMethod.CREDIT);
        this.app.host.hold();
        payment.onConfirm.run();
        this.app.host.runAllHeld();
        assertSame(PosPaymentKeys.PLACE, this.app.lastPlace());
        assertFalse(payment.authorizing.get());
        assertEquals("apiError.sale.cardDeclined", payment.error.get()
                .key());
        payment.onClose.run();
        assertSame(PosKeys.PLACE, this.app.lastPlace());
        assertEquals(1, pos().lines.get()
                .size());

        // discarding asks first
        pos().onDiscard.run();
        var question = (ConfirmScope<?>) this.app.getRootScope().dialog.get();
        assertNotNull(question);
        question.onYes.run();
        assertNull(pos().sale.get());
        assertEquals("pos", address());
        assertEquals(SaleStatus.CANCELLED, actions.run(new SaleGet().withSaleId(saleId))
                .sale()
                .sale()
                .status());
    }

    // :: The cash register

    @Test
    public void theDay_atTheRegister_withdrawalAndClosing() {
        signIn("elisa");
        this.app.flip("cash");
        assertSame(CashKeys.PLACE, this.app.lastPlace());
        var cash = cash();
        assertTrue(cash.canOperate.get());
        assertFalse(cash.history.get()
                .isEmpty());
        if (cash.status.get() == RegisterStatus.NO_REGISTER) {
            cash.openingText.input("150,00");
            cash.onOpenRegister.run();
        }
        assertEquals(RegisterStatus.OPEN, cash.status.get());
        var expected = cash.expected.get();
        var topUps = cash.topUps.get();

        cash.onMovement.run();
        var movement = (CashWithdrawalScope) this.app.getRootScope().modal.get();
        assertEquals(expected, movement.drawer.get());
        movement.amount.input(String.valueOf(expected / 100 + 1) + ",00");
        assertNotNull("more than the drawer", movement.amount.error.get());
        assertFalse(movement.canSave.get());
        movement.onKind.run(CashMovementKind.TOP_UP);
        movement.amount.input("50,00");
        assertEquals(Integer.valueOf(expected + 5_000), movement.after.get());
        movement.onSave.run();
        assertSame(CashKeys.PLACE, this.app.lastPlace());
        assertNull(this.app.getRootScope().modal.get());
        assertEquals(Integer.valueOf(topUps + 5_000), cash.topUps.get());
        assertEquals(Integer.valueOf(expected + 5_000), cash.expected.get());

        cash.onCloseRegister.run();
        assertSame(CashClosingKeys.PLACE, this.app.lastPlace());
        var closing = (CashClosingScope) this.app.getRootScope().modal.get();
        assertEquals(cash.expected.get(), closing.expected.get());
        closing.onCount.run(0, "3");
        closing.onCount.run(11, "7");
        assertEquals(Integer.valueOf(3 * 20_000 + 7 * 5), closing.counted.get());
        closing.onGoStep.run(2);
        assertEquals("cash-closing?cz-step=2", address());

        // closed and opened again: the count is kept on the client
        closing.onClose.run();
        cash.onCloseRegister.run();
        closing = (CashClosingScope) this.app.getRootScope().modal.get();
        assertEquals(Integer.valueOf(3 * 20_000 + 7 * 5), closing.counted.get());

        closing.onGoStep.run(4);
        if (closing.difference.get() != 0) {
            assertEquals("held at the discrepancy", Integer.valueOf(3), closing.step.get());
            assertNotNull(closing.stepError.get());
            assertFalse(closing.canConfirm.get());
            closing.onAcknowledge.run(true);
            closing.onGoStep.run(4);
        }
        assertEquals(Integer.valueOf(4), closing.step.get());
        assertTrue(closing.canConfirm.get());
        closing.onConfirm.run();
        if (closing.draftsWarning.get() != null) {
            closing.onForce.run(true);
            closing.onConfirm.run();
        }
        assertSame(CashKeys.PLACE, this.app.lastPlace());
        assertEquals(RegisterStatus.CLOSED, cash.status.get());
        assertEquals(Integer.valueOf(3 * 20_000 + 7 * 5), cash.closing.get());

        cash.onSelectDate.run(LocalDate.now()
                .minusDays(1));
        assertEquals("cash?cx-date=" + LocalDate.now()
                .minusDays(1), address());
        cash.onToday.run();
        assertEquals("cash", address());
    }

    // :: Helpers

    private void ensureRegister(long unitId) {
        var actions = this.app.actions();
        if (actions.run(new CashRegisterQuery()
                .withUnitId(unitId)
                .withDate(LocalDate.now()
                        .toString()))
                .registers()
                .stream()
                .noneMatch(register -> register.closing() == null)) {
            actions.run(new CashRegisterCreate().withRegister(new NewRegister(unitId, 20_000)));
        }
    }

    private ProductRow product(long unitId) {
        return this.app.actions()
                .run(new ProductQuery()
                        .withUnitId(unitId)
                        .withActive(true)
                        .withSize(100))
                .page()
                .items()
                .stream()
                .filter(row -> row.stock() >= 5 && row.price() > 1000)
                .findFirst()
                .orElseThrow();
    }

    private void signIn(String login) {
        this.app.host.startAt("");
        var signIn = (SignInScope) this.app.content();
        signIn.onSignIn.run(login, "petshop");
        assertEquals("signed in: " + signIn.error.message(), 0, signIn.error.code());
    }

    private String address() {
        return this.app.host.history()
                .current();
    }

    private RestrictedScope shell() {
        return (RestrictedScope) this.app.content();
    }

    private PosScope pos() {
        return (PosScope) shell().content.get();
    }

    private CashScope cash() {
        return (CashScope) shell().content.get();
    }
}
