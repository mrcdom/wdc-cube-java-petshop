package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.locale.ClientLocale;
import br.com.wdc.framework.cube.AbstractPresenter;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.api.customer.CepGet;
import br.com.wdc.petshop.api.customer.CustomerQuery;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.customer.CepDirectory;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.stocklevel.StockLevelKey;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.PetshopMessages.Language;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.address.AddressFormPresenter;
import br.com.wdc.petshop.presentation.component.address.AddressFormPresenter.AddressValue;
import br.com.wdc.petshop.presentation.component.address.AddressLine;
import br.com.wdc.petshop.presentation.component.customerpicker.CustomerPickerPresenter;
import br.com.wdc.petshop.presentation.component.customerpicker.CustomerPickerScope.CustomerOption;
import br.com.wdc.petshop.presentation.component.periodpicker.Period;
import br.com.wdc.petshop.presentation.component.periodpicker.PeriodPickerPresenter;
import br.com.wdc.petshop.presentation.component.productpicker.ProductPickerPresenter;
import br.com.wdc.petshop.presentation.component.productpicker.ProductPickerPresenter.Filter;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.DashboardKeys;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * The components several screens host (phase 3, slice 1), each on a section's presenter as its owner, on a test host
 * over a server of their own; and the actions they search with.
 */
public class ComponentsTest {

    private static TestServer server;

    private PetshopTestApplication app;

    /** The owner of the components: the dashboard's presenter, where the sign-in lands. */
    private AbstractPresenter<PetshopApplication, ?> owner;

    @BeforeClass
    public static void startServer() throws Exception {
        server = new TestServer();
    }

    @AfterClass
    public static void stopServer() throws Exception {
        server.close();
    }

    @Before
    public void start() {
        this.app = new PetshopTestApplication();
        this.app.host.startAt("");
        var signIn = (SignInScope) this.app.content();
        signIn.onSignIn.run("ana", "petshop");
        assertEquals(0, signIn.error.code());
        assertEquals(DashboardKeys.PLACE, this.app.lastPlace());
        this.owner = this.app.presenterOf(DashboardKeys.PLACE);
    }

    @After
    public void stop() {
        this.app.release();
    }

    /**
     * Names in the order the collations give (pet shop D31): accents and case aside, the numbers by their value. Equal
     * names under it may come either way (accents and case break the tie).
     */
    private static void assertSortedByName(List<String> names) {
        for (var i = 1; i < names.size(); i++) {
            assertTrue(names.get(i - 1) + " before " + names.get(i), naturally(names.get(i - 1), names.get(i)) <= 0);
        }
    }

    private static int naturally(String a, String b) {
        var left = chunks(a);
        var right = chunks(b);
        for (var i = 0; i < Math.min(left.size(), right.size()); i++) {
            var x = left.get(i);
            var y = right.get(i);
            var bothNumbers = Character.isDigit(x.charAt(0)) && Character.isDigit(y.charAt(0));
            var order = bothNumbers ? new java.math.BigInteger(x).compareTo(new java.math.BigInteger(y))
                    : x.compareTo(y);
            if (order != 0) {
                return order;
            }
        }
        return Integer.compare(left.size(), right.size());
    }

    /** The folded text (accents and case aside) in runs of digits and of the rest. */
    private static List<String> chunks(String text) {
        var folded = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        var out = new ArrayList<String>();
        var matcher = java.util.regex.Pattern.compile("\\d+|\\D+")
                .matcher(folded);
        while (matcher.find()) {
            out.add(matcher.group());
        }
        return out;
    }

    // :: The period picker

    @Test
    public void thePeriodPicker_tellsTheOwnerAPeriodItAccepts_otherThanTheOneShown() {
        var told = new ArrayList<Period>();
        var picker = new PeriodPickerPresenter(this.owner, told::add, List.of(Period.TODAY, Period.DAYS7,
                Period.DAYS30));
        assertEquals(List.of(Period.TODAY, Period.DAYS7, Period.DAYS30), picker.scope.options.get());
        picker.show(Period.DAYS7);
        assertEquals(Period.DAYS7, picker.scope.period.get());

        picker.scope.onPick.run(Period.DAYS7);
        picker.scope.onPick.run(Period.MONTHS6);
        picker.scope.onPick.run(null);
        assertEquals("the same, one not accepted, or none: nothing", List.of(), told);

        picker.scope.onPick.run(Period.DAYS30);
        assertEquals(List.of(Period.DAYS30), told);
        assertEquals("the owner decides, and shows it", Period.DAYS7, picker.scope.period.get());
    }

    // :: The customer picker

    private CustomerPickerPresenter customerPicker(List<Long> picked, List<String> cleared, Long exclude) {
        return new CustomerPickerPresenter(this.owner, new CustomerPickerPresenter.Handlers(picked::add, () -> cleared
                .add("cleared"), () -> exclude));
    }

    @Test
    public void theCustomerPicker_searchesFromTwoLetters_byName() {
        var picker = customerPicker(new ArrayList<>(), new ArrayList<>(), null);
        picker.scope.onSearch.run(" s ");
        assertEquals(List.of(), picker.scope.options.get());
        assertEquals("s", picker.scope.searched.get());

        picker.scope.onSearch.run(" silva ");
        var options = picker.scope.options.get();
        assertFalse(options.isEmpty());
        assertTrue(options.size() <= CustomerPickerPresenter.PAGE_SIZE);
        assertEquals("silva", picker.scope.searched.get());
        assertFalse(picker.scope.loading.get());
        assertSortedByName(options.stream()
                .map(option -> option.name)
                .toList());
        assertTrue(options.stream()
                .allMatch(option -> option.cpf.length() == 11 && !option.phone.isEmpty()));
    }

    @Test
    public void theCustomerPicker_leavesOutTheCustomerTheOwnerExcludes() {
        var first = customerPicker(new ArrayList<>(), new ArrayList<>(), null);
        first.scope.onSearch.run("silva");
        var excluded = first.scope.options.get()
                .get(0).id;

        var picker = customerPicker(new ArrayList<>(), new ArrayList<>(), excluded);
        picker.scope.onSearch.run("silva");
        assertTrue(picker.scope.options.get()
                .stream()
                .noneMatch(option -> option.id.equals(excluded)));
    }

    @Test
    public void theCustomerPicker_tellsTheOwnerThePick_andTheClearing() {
        var picked = new ArrayList<Long>();
        var cleared = new ArrayList<String>();
        var picker = customerPicker(picked, cleared, null);
        picker.scope.onSearch.run("silva");
        var option = picker.scope.options.get()
                .get(1);

        picker.scope.onPick.run(999_999L);
        assertEquals("one not offered: nothing", List.of(), picked);

        picker.scope.onPick.run(option.id);
        assertEquals(List.of(option.id), picked);
        assertEquals(option, picker.scope.selected.get());
        assertEquals(option.id, picker.selectedId());

        picker.scope.onClear.run();
        assertEquals(List.of("cleared"), cleared);
        assertNull(picker.scope.selected.get());
        picker.scope.onClear.run();
        assertEquals("nothing to clear", 1, cleared.size());
    }

    @Test
    public void theCustomerPicker_showsTheOwnersCustomer_readOnly() {
        var picker = customerPicker(new ArrayList<>(), new ArrayList<>(), null);
        picker.show(new CustomerOption(5L, "Rex's owner", "52998224725", ""));
        picker.setReadOnly(true);
        picker.setError(Messages.componentsCustomerPickerCaption());
        assertEquals(5L, picker.selectedId()
                .longValue());
        assertTrue(picker.scope.readOnly.get());
        assertEquals(Messages.componentsCustomerPickerCaption(), picker.scope.errorMessage.get());
    }

    // :: The product picker

    @Test
    public void theProductPicker_searchesTheOwnersSupplier_withTheUnitsStock() {
        var picker = new ProductPickerPresenter(this.owner, _ -> {
        }, () -> new Filter(3L, 2L, false));
        picker.scope.onSearch.run("");
        var options = picker.scope.options.get();
        assertFalse(options.isEmpty());
        assertTrue(picker.scope.total.get() >= options.size());
        assertSortedByName(options.stream()
                .map(option -> option.name)
                .toList());
        var products = ProductRepository.BEAN.get();
        for (var option : options.subList(0, Math.min(5, options.size()))) {
            var product = products.fetchById(option.id, null);
            assertEquals(3L, product.supplier()
                    .id()
                    .longValue());
            assertTrue(product.active());
            assertEquals("the unit's stock", StockLevelRepository.BEAN.get()
                    .fetchById(new StockLevelKey(option.id, 2L), null)
                    .quantity(), option.stock);
        }
    }

    @Test
    public void theProductPicker_tellsTheOwnerThePick_onlyWhileOn() {
        var picked = new ArrayList<Long>();
        var picker = new ProductPickerPresenter(this.owner, picked::add);
        picker.scope.onSearch.run("bone");
        var option = picker.scope.options.get()
                .get(0);
        assertEquals("bone", picker.scope.searched.get());
        assertEquals(option, picker.optionOf(option.id));

        picker.setEnabled(false);
        picker.scope.onPick.run(option.id);
        assertEquals(List.of(), picked);

        picker.setEnabled(true);
        picker.scope.onPick.run(option.id);
        assertEquals(List.of(option.id), picked);
        picker.show(option);
        assertEquals(option, picker.scope.selected.get());
    }

    @Test
    public void theProductPicker_withTheInactive_findsMore() {
        var active = new ProductPickerPresenter(this.owner, _ -> {
        });
        active.scope.onSearch.run("");
        var all = new ProductPickerPresenter(this.owner, _ -> {
        }, () -> new Filter(null, null, true));
        all.scope.onSearch.run("");
        assertTrue(all.scope.total.get() > active.scope.total.get());
    }

    // :: The address form

    @Test
    public void theAddressLine_isReadAndWrittenBack() {
        var line = AddressLine.parse("Rua Augusta, 123, apto 4, fundos — Consolação");
        assertEquals(new AddressLine("Rua Augusta", "123", "apto 4, fundos", "Consolação"), line);
        assertEquals("Rua Augusta, 123, apto 4, fundos — Consolação", line.compose());
        assertEquals("Rua Augusta, 123", new AddressLine(" Rua Augusta ", "123", "", " ").compose());
        assertEquals(new AddressLine("Sem número", "", "", ""), AddressLine.parse("Sem número"));
    }

    @Test
    public void theAddressForm_showsTheOwnersAddress_andReadsItBack() {
        var form = new AddressFormPresenter(this.owner);
        form.show(new AddressValue("01310100", "Avenida Paulista, 1000, apto 4 — Bela Vista"));
        assertEquals("Avenida Paulista", form.scope.street.get());
        assertEquals("apto 4", form.scope.complement.get());
        assertEquals("", form.scope.city.get());
        form.complete();
        assertEquals("São Paulo", form.scope.city.get());
        assertEquals("the lookup kept what was typed", "Avenida Paulista", form.scope.street.get());
        assertEquals(new AddressValue("01310100", "Avenida Paulista, 1000, apto 4 — Bela Vista"), form.read());
    }

    @Test
    public void aCompleteCep_looksTheAddressUp_andTellsTheOwner() {
        var changes = new ArrayList<String>();
        var form = new AddressFormPresenter(this.owner, () -> changes.add("changed"));
        form.scope.cep.input("80010-");
        assertEquals("80010", form.scope.cep.get());
        assertEquals(Messages.componentsAddressCepDigits(), form.scope.cep.error.get());

        form.scope.cep.input("80010-000");
        var expected = CepDirectory.find("80010000");
        assertEquals("80010000", form.scope.cep.get());
        assertEquals(expected.street(), form.scope.street.get());
        assertEquals(expected.district(), form.scope.district.get());
        assertEquals("Curitiba", form.scope.city.get());
        assertEquals("PR", form.scope.state.get());
        assertFalse(form.scope.looking.get());
        assertNull(form.scope.cep.error.get());
        assertTrue("the owner marks its draft", changes.size() >= 2);
    }

    @Test
    public void anUnknownCep_isMarked() {
        var form = new AddressFormPresenter(this.owner);
        form.scope.cep.input("99999999");
        assertEquals(Messages.componentsAddressCepNotFound(), form.scope.cep.error.get());
        assertEquals("", form.scope.city.get());
        assertFalse(form.valid());
    }

    @Test
    public void theRequiredFields_areMarkedOnceTheOwnerTriesToSave() {
        var form = new AddressFormPresenter(this.owner);
        assertTrue("an empty address may be saved", form.submit());
        form.show(new AddressValue("01310100", ""));
        assertNull(form.scope.street.error.get());
        assertFalse(form.submit());
        assertEquals(Messages.componentsAddressStreetRequired(), form.scope.street.error.get());

        form.scope.street.input("Rua Augusta");
        assertNull(form.scope.street.error.get());
        assertEquals(Messages.componentsAddressNumberRequired(), form.scope.number.error.get());
        form.scope.number.input("s/n");
        assertTrue(form.submit());
    }

    @Test
    public void whatIsTyped_isKept_cutToTheFieldsLength() {
        var form = new AddressFormPresenter(this.owner);
        var long90 = "x".repeat(90);
        form.scope.complement.input(long90);
        assertEquals(80, form.scope.complement.get()
                .length());
        form.scope.district.input("Centro");
        assertEquals("Centro", form.scope.district.get());
    }

    @Test
    public void showingAnotherAddress_dropsALookupOnItsWay() throws Exception {
        var form = new AddressFormPresenter(this.owner);
        this.app.host.hold();
        form.scope.cep.input("80010000");
        assertTrue(form.scope.looking.get());
        form.show(new AddressValue("", "Rua Nova, 1"));
        this.app.host.runAllHeld();
        assertEquals("Rua Nova", form.scope.street.get());
        assertEquals("", form.scope.city.get());
        assertFalse(form.scope.looking.get());
    }

    // :: The actions they search with

    @Test
    public void aCepOutsideTheRanges_isNotFound() {
        var actions = this.app.actions();
        var unknown = new CepGet().withCep("99999999");
        var failure = assertThrows(ApiException.class, () -> actions.run(unknown));
        assertEquals(CustomerStructs.Error.CEP_NOT_FOUND.code(), failure.code());
        var found = this.app.actions()
                .run(new CepGet().withCep("13010-000"))
                .address();
        assertEquals("13010000", found.cep());
        assertEquals("Campinas", found.city());
        assertEquals(2L, found.unitId()
                .longValue());
    }

    @Test
    public void aPagePastTheLast_isTheLast_andThePageHasAMostSize() {
        var actions = this.app.actions();
        var first = actions.run(new CustomerQuery()
                .withSearch("silva")
                .withSize(10))
                .page();
        assertTrue(first.totalPages() > 1);
        var past = actions.run(new CustomerQuery()
                .withSearch("silva")
                .withSize(10)
                .withPage(10_000))
                .page();
        assertEquals(first.totalPages() - 1, past.page()
                .intValue());
        assertFalse(past.items()
                .isEmpty());
        var ofUnit = actions.run(new CustomerQuery()
                .withUnitId(3L)
                .withSize(100))
                .page();
        assertTrue(ofUnit.items()
                .stream()
                .allMatch(row -> row.unitId() == 3L));
        var pastTheCap = new ProductQuery().withSize(500);
        var tooMany = assertThrows(ApiException.class, () -> actions.run(pastTheCap));
        assertEquals(Api.Error.INVALID_INPUT.code(), tooMany.code());
    }

    @Test
    public void theProducts_comeByNameInTheUsersLanguage() {
        this.app.setClientLocale(new ClientLocale("pt-BR", "America/Sao_Paulo"));
        var rows = this.app.actions()
                .run(new ProductQuery()
                        .withSearch("racao filhotes")
                        .withSize(50))
                .page()
                .items();
        assertFalse(rows.isEmpty());
        var inPortuguese = ProductRepository.BEAN.get()
                .with(PetshopAmbient.of(Language.PT_BR, LocalDate.now()))
                .fetchById(rows.get(0)
                        .id(), null)
                .name();
        assertEquals(inPortuguese, rows.get(0)
                .name());
        assertSortedByName(rows.stream()
                .map(ProductRow::name)
                .toList());
        var sizes = rows.stream()
                .map(ProductRow::name)
                .filter(name -> name.startsWith("Ração Filhotes Aqualume Peru "))
                .toList();
        assertTrue("the weights by their value: " + sizes, sizes.size() < 2 || naturally(sizes.get(0), sizes.get(
                sizes.size() - 1)) < 0);
    }
}
