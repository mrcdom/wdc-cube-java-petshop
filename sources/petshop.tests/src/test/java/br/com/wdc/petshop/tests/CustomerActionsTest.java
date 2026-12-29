package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.function.Function;

import br.com.wdc.framework.api.ActionRunner;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.customer.CustomerCreate;
import br.com.wdc.petshop.api.customer.CustomerDelete;
import br.com.wdc.petshop.api.customer.CustomerFacetsGet;
import br.com.wdc.petshop.api.customer.CustomerFacetsGet.UnitCount;
import br.com.wdc.petshop.api.customer.CustomerGet;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet;
import br.com.wdc.petshop.api.customer.CustomerQuery;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerFields;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSituation;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSort;
import br.com.wdc.petshop.api.customer.CustomerUpdate;
import br.com.wdc.petshop.api.pet.PetQuery;
import br.com.wdc.petshop.api.pet.PetStructs.Sex;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/** The subject {@code customer}'s actions, as each profile runs them, on a server of their own. */
public class CustomerActionsTest {

    private static TestServer server;

    private PetshopTestApplication app;

    @BeforeClass
    public static void startServer() throws Exception {
        server = new TestServer();
    }

    @AfterClass
    public static void stopServer() throws Exception {
        server.close();
    }

    @After
    public void stop() {
        if (this.app != null) {
            this.app.release();
        }
    }

    /** The actions of {@code login}, signed in. */
    private ActionRunner as(String login) {
        if (this.app != null) {
            this.app.release();
        }
        this.app = new PetshopTestApplication();
        this.app.host.startAt("");
        var signIn = (SignInScope) this.app.content();
        signIn.onSignIn.run(login, "petshop");
        assertEquals(0, signIn.error.code());
        return this.app.actions();
    }

    private static void assertFails(ApiError error, Runnable call) {
        var failure = assertThrows(ApiException.class, call::run);
        assertEquals(error.code(), failure.code());
    }

    private static CustomerFields fields(String name, String cpf) {
        return new CustomerFields(name, cpf, List.of("(11) 91234-5678"), "nova@petmail.example", "01310-100",
                "Avenida Paulista, 1000 — Bela Vista", null, true, 1L);
    }

    /** A valid CPF no seeded customer has (11 digits from a base, with its check digits). */
    private static String cpfOf(String base9) {
        var digits = new StringBuilder(base9);
        for (var length = 9; length <= 10; length++) {
            var sum = 0;
            for (var i = 0; i < length; i++) {
                sum += (digits.charAt(i) - '0') * (length + 1 - i);
            }
            var rest = (sum * 10) % 11;
            digits.append(rest == 10 ? 0 : rest);
        }
        return digits.toString();
    }

    // :: The list

    @Test
    public void theList_filtersBySituationAndUnit_andSortsByAnyField() {
        var actions = as("bruno");
        var debtors = actions.run(new CustomerQuery()
                .withSituation(CustomerSituation.DEBTOR)
                .withUnitId(2L)
                .withSize(100))
                .page();
        assertFalse(debtors.items()
                .isEmpty());
        assertTrue(debtors.items()
                .stream()
                .allMatch(
                        row -> row.situation() == CustomerSituation.DEBTOR && row.unitId() == 2L && row.balance() < 0));

        var byBalance = actions.run(new CustomerQuery()
                .withSort(List.of(SortTerm.asc(CustomerSort.BALANCE), SortTerm.asc(CustomerSort.NAME)))
                .withSize(30))
                .page()
                .items();
        for (var i = 1; i < byBalance.size(); i++) {
            assertTrue(byBalance.get(i - 1)
                    .balance() <= byBalance.get(i)
                            .balance());
        }
        var byPets = actions.run(new CustomerQuery()
                .withSort(List.of(SortTerm.desc(CustomerSort.PET_COUNT)))
                .withSize(10))
                .page()
                .items();
        assertTrue(byPets.get(0)
                .petCount() >= byPets.get(9)
                        .petCount());
        var byUnit = actions.run(new CustomerQuery()
                .withSort(List.of(SortTerm.asc(CustomerSort.UNIT_NAME)))
                .withSize(1))
                .page()
                .items();
        assertEquals("Belo Horizonte comes first", "Belo Horizonte", byUnit.get(0)
                .unitName());
    }

    @Test
    public void theFacets_countEachValue_withoutItsOwnFilter() {
        var actions = as("ana");
        var facets = actions.run(new CustomerFacetsGet()
                .withSituation(CustomerSituation.ACTIVE)
                .withUnitId(1L))
                .facets();
        var list = actions.run(new CustomerQuery()
                .withSituation(CustomerSituation.ACTIVE)
                .withUnitId(1L)
                .withSize(1))
                .page();
        assertEquals(list.totalItems(), facets.total());
        assertEquals(List.of(CustomerSituation.ACTIVE, CustomerSituation.INACTIVE, CustomerSituation.DEBTOR),
                facets.situations()
                        .stream()
                        .map(each -> each.situation())
                        .toList());
        var ofUnit = actions.run(new CustomerQuery()
                .withUnitId(1L)
                .withSize(1))
                .page()
                .totalItems();
        assertEquals("the situations under the unit alone", ofUnit.intValue(), facets.situations()
                .stream()
                .mapToInt(each -> each.count())
                .sum());
        assertEquals("every unit, by name", List.of("Belo Horizonte", "Campinas", "Curitiba", "São Paulo"),
                facets.units()
                        .stream()
                        .map(UnitCount::name)
                        .toList());
        var active = actions.run(new CustomerQuery()
                .withSituation(CustomerSituation.ACTIVE)
                .withSize(1))
                .page()
                .totalItems();
        assertEquals("the units under the situation alone", active.intValue(), facets.units()
                .stream()
                .mapToInt(UnitCount::count)
                .sum());
    }

    // :: The record

    @Test
    public void aCustomer_isFound_orNot() {
        var actions = as("carla");
        var customer = actions.run(new CustomerGet().withCustomerId(1L))
                .customer();
        assertEquals(1L, customer.id()
                .longValue());
        assertNotNull(customer.unitName());
        assertEquals(16, customer.createdAt()
                .length());
        assertFails(CustomerStructs.Error.CUSTOMER_NOT_FOUND, () -> actions.run(new CustomerGet().withCustomerId(
                999_999L)));
    }

    @Test
    public void aCustomer_isRegistered_changed_andDeleted_byWhoMay() {
        var vet = as("carla");
        var cpf = cpfOf("123987456");
        assertFails(Api.Error.FORBIDDEN, () -> vet.run(new CustomerCreate().withFields(fields("Nova Tutora", cpf))));

        var cashier = as("elisa");
        var created = cashier.run(new CustomerCreate().withFields(fields("  Nova Tutora  ", cpf)))
                .customer();
        assertEquals("Nova Tutora", created.name());
        assertEquals(cpf, created.cpf());
        assertEquals(List.of("11912345678"), created.phones());
        assertEquals("01310100", created.cep());
        assertEquals(0, created.balance()
                .intValue());
        assertEquals(CustomerSituation.ACTIVE, created.situation());
        assertEquals(0, created.petCount()
                .intValue());
        assertFails(CustomerStructs.Error.CPF_TAKEN, () -> cashier.run(new CustomerCreate().withFields(fields(
                "Outra Tutora", cpf))));

        var changed = cashier.run(new CustomerUpdate()
                .withCustomerId(created.id())
                .withFields(new CustomerFields("Nova Tutora Silva", cpf, List.of("11912345678", "1133334444"), "", "",
                        "", 1L, false, null)))
                .customer();
        assertEquals("Nova Tutora Silva", changed.name());
        assertEquals(List.of("11912345678", "1133334444"), changed.phones());
        assertEquals(1L, changed.referredBy()
                .longValue());
        assertEquals("the unit stays", 1L, changed.unitId()
                .longValue());
        assertFalse(changed.marketing());

        assertFails(Api.Error.FORBIDDEN, () -> cashier.run(new CustomerDelete().withCustomerId(created.id())));
        var receptionist = as("bruno");
        receptionist.run(new CustomerDelete().withCustomerId(created.id()));
        assertFails(CustomerStructs.Error.CUSTOMER_NOT_FOUND, () -> receptionist.run(new CustomerGet().withCustomerId(
                created.id())));
    }

    @Test
    public void aRegistration_isChecked_fieldByField() {
        var actions = as("ana");
        var cpf = cpfOf("987123654");
        Function<CustomerFields, Runnable> create = fields -> () -> actions.run(new CustomerCreate().withFields(
                fields));
        assertFails(CustomerStructs.Error.INVALID_NAME, create.apply(fields("Al", cpf)));
        assertFails(CustomerStructs.Error.INVALID_CPF, create.apply(fields("Nova Tutora", "12345678900")));
        assertFails(CustomerStructs.Error.INVALID_CPF, create.apply(fields("Nova Tutora", "11111111111")));
        assertFails(CustomerStructs.Error.PHONE_REQUIRED, create.apply(new CustomerFields("Nova Tutora", cpf, List
                .of(), "", "", "", null, false, null)));
        var phone = assertThrows(ApiException.class, create.apply(new CustomerFields("Nova Tutora", cpf, List.of(
                "1234"), "", "", "", null, false, null))::run);
        assertEquals(CustomerStructs.Error.INVALID_PHONE.code(), phone.code());
        assertEquals("1234", phone.params()
                .get("phone"));
        assertFails(CustomerStructs.Error.INVALID_EMAIL, create.apply(new CustomerFields("Nova Tutora", cpf, List.of(
                "11912345678"), "sem-arroba", "", "", null, false, null)));
        assertFails(CustomerStructs.Error.INVALID_CEP, create.apply(new CustomerFields("Nova Tutora", cpf, List.of(
                "11912345678"), "", "0131", "", null, false, null)));
        assertFails(CustomerStructs.Error.REFERRER_MISSING, create.apply(new CustomerFields("Nova Tutora", cpf, List
                .of("11912345678"), "", "", "", 999_999L, false, null)));
        assertFails(CustomerStructs.Error.UNIT_MISSING, create.apply(new CustomerFields("Nova Tutora", cpf, List.of(
                "11912345678"), "", "", "", null, false, 99L)));
        // the customer's own CPF read first: only the update is expected to fail
        var ownCpf = actions.run(new CustomerGet().withCustomerId(1L))
                .customer()
                .cpf();
        var referredBySelf = new CustomerUpdate()
                .withCustomerId(1L)
                .withFields(new CustomerFields("Tutora", ownCpf, List.of("11912345678"), "", "", "", 1L, false, null));
        var updateSelf = assertThrows(ApiException.class, () -> actions.run(referredBySelf));
        assertEquals("not their own referrer", CustomerStructs.Error.REFERRER_MISSING.code(), updateSelf.code());
    }

    @Test
    public void aCustomerWithVisits_isNotDeleted() {
        var actions = as("ana");
        var withPets = actions.run(new CustomerQuery()
                .withSort(List.of(SortTerm.desc(CustomerSort.PET_COUNT)))
                .withSize(1))
                .page()
                .items()
                .get(0);
        assertFails(CustomerStructs.Error.CUSTOMER_IN_USE, () -> actions.run(new CustomerDelete().withCustomerId(
                withPets.id())));
    }

    @Test
    public void aDeletedCustomer_takesTheirPetsAlong() {
        var actions = as("ana");
        var cpf = cpfOf("555444333");
        var customer = actions.run(new CustomerCreate().withFields(fields("Tutora Com Pet", cpf)))
                .customer();
        var pets = PetRepository.BEAN.get();
        var pet = pets.fetchById(1L, null)
                .withId(null)
                .withCustomer(new br.com.wdc.petshop.domain.customer.Customer().withId(customer.id()))
                .withFather(null)
                .withMother(null);
        pets.insert(pet);
        assertEquals(1, actions.run(new PetQuery().withCustomerId(customer.id()))
                .page()
                .items()
                .size());
        actions.run(new CustomerDelete().withCustomerId(customer.id()));
        assertEquals(0, pets.count(new PetCriteria().withPetId(pet.id())));
    }

    // :: The tabs

    @Test
    public void thePets_comeByName_withTheirSpeciesAndBreed() {
        var actions = as("carla");
        var owner = actions.run(new CustomerQuery()
                .withSort(List.of(SortTerm.desc(CustomerSort.PET_COUNT)))
                .withSize(1))
                .page()
                .items()
                .get(0);
        var pets = actions.run(new PetQuery().withCustomerId(owner.id()))
                .page()
                .items();
        assertEquals(owner.petCount()
                .intValue(), pets.size());
        for (var i = 1; i < pets.size(); i++) {
            assertTrue(pets.get(i - 1)
                    .name()
                    .compareToIgnoreCase(pets.get(i)
                            .name()) <= 0);
        }
        assertTrue(pets.stream()
                .allMatch(pet -> !pet.speciesName()
                        .isEmpty() && List.of(Sex.M, Sex.F)
                                .contains(pet.sex())));
    }

    @Test
    public void theHistory_bringsTheVisitsAndPurchases_mostRecentFirst() {
        var actions = as("bruno");
        var owner = actions.run(new CustomerQuery()
                .withSort(List.of(SortTerm.desc(CustomerSort.PET_COUNT)))
                .withSize(1))
                .page()
                .items()
                .get(0);
        var history = actions.run(new CustomerHistoryGet().withCustomerId(owner.id()))
                .history();
        assertFalse(history.visits()
                .isEmpty());
        assertTrue(history.visits()
                .size() <= 100);
        for (var i = 1; i < history.visits()
                .size(); i++) {
            assertTrue(history.visits()
                    .get(i - 1)
                    .start()
                    .compareTo(history.visits()
                            .get(i)
                            .start()) >= 0);
        }
        var visit = history.visits()
                .get(0);
        assertFalse(visit.serviceNames()
                .isEmpty());
        assertTrue(visit.price() >= 0);
        for (var i = 1; i < history.sales()
                .size(); i++) {
            assertTrue(history.sales()
                    .get(i - 1)
                    .at()
                    .compareTo(history.sales()
                            .get(i)
                            .at()) >= 0);
        }
        assertTrue(history.sales()
                .stream()
                .allMatch(sale -> !sale.methods()
                        .isEmpty()
                        && sale.methods()
                                .size() == sale.methods()
                                        .stream()
                                        .distinct()
                                        .count()));
        assertFails(CustomerStructs.Error.CUSTOMER_NOT_FOUND, () -> actions.run(new CustomerHistoryGet()
                .withCustomerId(999_999L)));
    }
}
