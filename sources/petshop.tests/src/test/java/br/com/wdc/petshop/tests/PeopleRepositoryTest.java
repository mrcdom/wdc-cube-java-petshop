package br.com.wdc.petshop.tests;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.domain.criteria.Criterion;
import br.com.wdc.framework.domain.exception.ConstraintViolationException;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.PetshopTransactions;
import br.com.wdc.petshop.domain.breed.Breed;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerPhone;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.medicalnote.MedicalNote;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteCriteria;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteRepository;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.pet.PetSex;
import br.com.wdc.petshop.domain.pet.PetWeight;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.vaccine.Vaccine;
import br.com.wdc.petshop.domain.vaccine.VaccineCriteria;
import br.com.wdc.petshop.domain.vaccine.VaccineRepository;
import br.com.wdc.petshop.i18n.PetshopMessages.Language;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * The customers, the pets, their vaccines and medical notes over the seeded database. The seed's dates are relative to
 * its anchor, so its counts and records are the same whatever the day.
 */
public class PeopleRepositoryTest {

    private static TestServer server;

    private static LocalDate today;

    @BeforeClass
    public static void start() throws Exception {
        server = new TestServer();
        today = LocalDate.now();
    }

    @AfterClass
    public static void stop() throws Exception {
        server.close();
    }

    private static PetshopAmbient in(Language language) {
        return PetshopAmbient.of(language, today);
    }

    private static CustomerRepository customers(Language language) {
        return CustomerRepository.BEAN.get()
                .with(in(language));
    }

    private static PetRepository pets(Language language) {
        return PetRepository.BEAN.get()
                .with(in(language));
    }

    private static VaccineRepository vaccines(Language language) {
        return VaccineRepository.BEAN.get()
                .with(in(language));
    }

    private static MedicalNoteRepository notes(Language language) {
        return MedicalNoteRepository.BEAN.get()
                .with(in(language));
    }

    private static void rolledBack(Consumer<Void> work) {
        PetshopTransactions.BEAN.get()
                .required(tx -> {
                    tx.setRollbackOnly();
                    work.accept(null);
                });
    }

    private static Customer newCustomer(String name, int balance, LocalDateTime createdAt, String... phones) {
        return new Customer()
                .withName(name)
                .withCpf("52998224725")
                .withEmail("someone@petmail.example")
                .withCep("01310100")
                .withAddress("Avenida Paulista, 1000 — Bela Vista")
                .withMarketing(true)
                .withBalance(balance)
                .withCreatedAt(createdAt)
                .withUnit(new Unit().withId(1L))
                .withPhones(List.of(phones)
                        .stream()
                        .map(phone -> new CustomerPhone().withPhone(phone))
                        .toList());
    }

    // :: The seed

    @Test
    public void theSeedHasTheTypeScriptSeedsPeople() {
        assertEquals(2400, customers(Language.EN_US).count(new CustomerCriteria()));
        assertEquals(3600, pets(Language.EN_US).count(new PetCriteria()));
        assertEquals(6868, vaccines(Language.EN_US).count(new VaccineCriteria()));
        var first = customers(Language.EN_US).fetchById(1L, null);
        assertEquals("Olívia Mendes Dias", first.name());
        assertEquals(Long.valueOf(4), first.unit()
                .id());
    }

    // :: Customers

    @Test
    public void aCustomer_bringsTheirPhonesInOrder_theirPets_andTheirPetCount() {
        var projection = customers(Language.EN_US).newProjection()
                .withPhones(PV.singletonList(new CustomerPhone()
                        .withPosition(PV.i32)
                        .withPhone(PV.str), null))
                .withPets(PV.singletonList(new Pet()
                        .withId(PV.i64)
                        .withName(PV.str), new PetCriteria()))
                .withPetCount(PV.i32);
        var first = customers(Language.EN_US).fetchById(1L, projection);
        assertEquals("31975780608", first.phones()
                .get(0)
                .phone());
        assertEquals(Integer.valueOf(1), first.phones()
                .get(0)
                .position());
        assertEquals(first.pets()
                .size(),
                first.petCount()
                        .intValue());
        assertTrue(first.petCount() >= 1);
    }

    @Test
    public void theSearch_findsEveryWord_accentsAndCaseAside_inTheNameTheCpfTheEmailOrAPhone() {
        var byName = customers(Language.EN_US).fetch(new CustomerCriteria()
                .withSearch("OLIVIA dias")
                .withCustomerId(1L));
        assertEquals(1, byName.size());
        assertEquals("by a phone's digits", 1, customers(Language.EN_US).count(new CustomerCriteria()
                .withSearch("975780608")
                .withCustomerId(1L)));
        assertEquals("every word must appear", 0, customers(Language.EN_US).count(new CustomerCriteria()
                .withSearch(
                        "olivia zzzz")
                .withCustomerId(1L)));
        var any = new CustomerCriteria()
                .withSearch(search -> {
                    search.or();
                    search.words("olivia zzzz");
                })
                .withCustomerId(1L);
        assertEquals("after or(), any word", 1, customers(Language.EN_US).count(any));
    }

    @Test
    public void theSituation_isOnTheAmbientsDay() {
        rolledBack(_ -> {
            var repo = customers(Language.EN_US);
            var fresh = newCustomer("Nova Cliente", 0, today.atTime(9, 0), "11987654321");
            var debtor = newCustomer("Devedor", -1500, today.atTime(9, 0));
            var gone = newCustomer("Sumido", 0, today.minusDays(200)
                    .atTime(9, 0));
            repo.insert(fresh);
            repo.insert(debtor);
            repo.insert(gone);
            var projection = repo.newProjection()
                    .withSituation(CustomerSituation.ACTIVE);
            assertEquals(CustomerSituation.ACTIVE, repo.fetchById(fresh.id(), projection)
                    .situation());
            assertEquals(CustomerSituation.DEBTOR, repo.fetchById(debtor.id(), projection)
                    .situation());
            assertEquals(CustomerSituation.INACTIVE, repo.fetchById(gone.id(), projection)
                    .situation());
            assertEquals("on a day long before, the registration was recent", CustomerSituation.ACTIVE,
                    CustomerRepository.BEAN.get()
                            .with(PetshopAmbient.of(Language.EN_US, today.minusDays(150)))
                            .fetchById(gone.id(), projection)
                            .situation());
            var ids = List.of(fresh.id(), debtor.id(), gone.id());
            var debtors = repo.fetch(new CustomerCriteria()
                    .withSituation(CustomerSituation.DEBTOR)
                    .withAnyOf(ids.stream()
                            .map(id -> new CustomerCriteria().withCustomerId(id))
                            .toList()));
            assertEquals(List.of(debtor.id()), debtors.stream()
                    .map(Customer::id)
                    .toList());
            var ordered = repo.fetch(new CustomerCriteria()
                    .withAnyOf(ids.stream()
                            .map(id -> new CustomerCriteria().withCustomerId(id))
                            .toList())
                    .withOrderBy(SortTerm.asc(CustomerCriteria.Field.SITUATION)));
            assertEquals("ACTIVE, DEBTOR, INACTIVE", List.of(fresh.id(), debtor.id(), gone.id()), ordered.stream()
                    .map(Customer::id)
                    .toList());
        });
    }

    @Test
    public void thePhones_areWrittenWithTheCustomer_rewrittenWhenChanged_andDeletedWithThem() {
        rolledBack(_ -> {
            var repo = customers(Language.EN_US);
            var customer = newCustomer("Com Telefones", 0, today.atTime(10, 0), "11911111111", "1133334444");
            assertTrue(repo.insert(customer));
            var projection = repo.newProjection()
                    .withPhones(PV.singletonList(new CustomerPhone().withPhone(PV.str), null));
            var read = repo.fetchById(customer.id(), projection);
            assertEquals(List.of("11911111111", "1133334444"), read.phones()
                    .stream()
                    .map(CustomerPhone::phone)
                    .toList());

            var changed = repo.fetchById(customer.id(), projection)
                    .withPhones(List.of(new CustomerPhone().withPhone("11922222222")));
            assertTrue(repo.update(changed, read, projection));
            assertEquals(List.of("11922222222"), repo.fetchById(customer.id(), projection)
                    .phones()
                    .stream()
                    .map(CustomerPhone::phone)
                    .toList());
            assertFalse("the same phones are no change", repo.update(changed, repo.fetchById(customer.id(),
                    projection), projection));

            assertEquals(1, repo.delete(new CustomerCriteria().withCustomerId(customer.id())));
            assertNull(repo.fetchById(customer.id(), null));
        });
        var customers = customers(Language.EN_US);
        var everyone = new CustomerCriteria();
        assertThrows(InvalidRequestException.class, () -> customers.delete(everyone));
    }

    @Test
    public void aQueryFromTheCustomers_doesNotBringTheirPetsCustomersPetsAgain() {
        var projection = customers(Language.EN_US).newProjection()
                .withPets(PV.singletonList(new Pet()
                        .withId(PV.i64)
                        .withCustomer(new Customer()
                                .withId(PV.i64)
                                .withPets(PV.singletonList(new Pet().withId(PV.i64), null))),
                        null));
        var inEnglish = customers(Language.EN_US);
        assertThrows(InvalidRequestException.class, () -> inEnglish.fetchById(1L, projection));
    }

    // :: Pets

    @Test
    public void aPet_readsItsTranslatedTexts_inTheAmbientsLanguage() {
        var first = PetRepository.BEAN.get()
                .with(in(Language.EN_US))
                .fetchById(1L, null);
        assertEquals("Green", first.coat());
        assertEquals("Verde", pets(Language.PT_BR).fetchById(1L, null)
                .coat());
        assertEquals(AnimalSize.S, first.size());
        assertEquals(PetSex.M, first.sex());
        assertEquals("reptile", first.species()
                .id());
        assertEquals("", first.allergies());
    }

    @Test
    public void aPet_bringsItsWeighingsInOrder_andItsVaccines_inTheParentsLanguage() {
        var projection = pets(Language.PT_BR).newProjection()
                .withWeights(PV.singletonList(new PetWeight()
                        .withDate(LocalDate.MIN)
                        .withGrams(PV.i32), null))
                .withVaccines(PV.singletonList(new Vaccine()
                        .withName(PV.str)
                        .withDate(LocalDate.MIN),
                        new VaccineCriteria().withOrderBy(
                                VaccineCriteria.OrderBy.MOST_RECENT_FIRST)));
        var first = pets(Language.PT_BR).fetchById(1L, projection);
        assertEquals(5, first.weights()
                .size());
        assertEquals(810, first.weights()
                .get(0)
                .grams()
                .intValue());
        var dates = first.weights()
                .stream()
                .map(PetWeight::date)
                .toList();
        assertEquals("in their order: oldest first", dates.stream()
                .sorted()
                .toList(), dates);

        var withVaccines = pets(Language.PT_BR).fetch(new PetCriteria()
                .withSpeciesId("cat")
                .withProjection(projection), 0, 50)
                .stream()
                .filter(pet -> !pet.vaccines()
                        .isEmpty())
                .findFirst()
                .orElseThrow();
        var vaccineNames = withVaccines.vaccines()
                .stream()
                .map(Vaccine::name)
                .toList();
        assertTrue(vaccineNames.toString(), vaccineNames.stream()
                .allMatch(name -> List.of("V5 (polivalente felina)", "Antirrábica", "FeLV")
                        .contains(name)));
        var vaccineDates = withVaccines.vaccines()
                .stream()
                .map(Vaccine::date)
                .toList();
        assertEquals("the most recent first", vaccineDates.stream()
                .sorted(java.util.Comparator.reverseOrder())
                .toList(), vaccineDates);
    }

    @Test
    public void thePetsSearch_findsTheCustomersAndTheBreedsNames_inTheLanguage() {
        rolledBack(_ -> {
            var customer = newCustomer("Joaquim Brandão", 0, today.atTime(9, 0));
            customers(Language.EN_US).insert(customer);
            var pet = new Pet()
                    .withCustomer(customer)
                    .withName("Pipoca")
                    .withSpecies(new Species().withId("dog"))
                    .withBreed(new Breed().withId(59L))
                    .withSize(AnimalSize.M)
                    .withSex(PetSex.F)
                    .withCoat("Caramelo")
                    .withNeutered(true)
                    .withWeights(List.of(new PetWeight()
                            .withDate(today.minusDays(30))
                            .withGrams(12000),
                            new PetWeight()
                                    .withDate(today)
                                    .withGrams(12500)));
            pets(Language.PT_BR).insert(pet);
            var mine = new PetCriteria().withCustomerId(customer.id());
            assertEquals("the customer's name, accents aside", 1, pets(Language.PT_BR).count(new PetCriteria()
                    .withSearch(
                            "brandao pipoca")
                    .withCustomerId(customer.id())));
            assertEquals("the breed's name in Portuguese", 1, pets(Language.PT_BR).count(new PetCriteria()
                    .withSearch(
                            "srd medio")
                    .withCustomerId(customer.id())));
            assertEquals("not in English", 0, pets(Language.EN_US).count(new PetCriteria()
                    .withSearch("srd medio")
                    .withCustomerId(customer.id())));
            assertEquals("the species' name in English", 1, pets(Language.EN_US).count(new PetCriteria()
                    .withSearch("dog")
                    .withCustomerId(customer.id())));
            assertEquals("Caramelo", pets(Language.EN_US).fetch(mine)
                    .get(0)
                    .coat());

            // the weighings: rewritten when changed, deleted with the pet
            var projection = pets(Language.PT_BR).newProjection()
                    .withWeights(PV.singletonList(new PetWeight()
                            .withDate(LocalDate.MIN)
                            .withGrams(PV.i32), null));
            var read = pets(Language.PT_BR).fetchById(pet.id(), projection);
            assertEquals(2, read.weights()
                    .size());
            var lighter = pets(Language.PT_BR).fetchById(pet.id(), projection)
                    .withWeights(List.of(new PetWeight()
                            .withDate(today)
                            .withGrams(11800)));
            assertTrue(pets(Language.PT_BR).update(lighter, read, projection));
            assertEquals(List.of(11800), pets(Language.PT_BR).fetchById(pet.id(), projection)
                    .weights()
                    .stream()
                    .map(PetWeight::grams)
                    .toList());
            assertEquals(1, pets(Language.PT_BR).delete(mine));
        });
    }

    @Test
    public void aPetWithVaccines_isNotDeleted_beforeThem() {
        var vaccinated = vaccines(Language.EN_US).fetch(new VaccineCriteria(), 0, 1)
                .get(0)
                .pet()
                .id();
        assertThrows(ConstraintViolationException.class, () -> rolledBack(_ -> pets(Language.EN_US).delete(
                new PetCriteria().withPetId(vaccinated))));
    }

    @Test
    public void aPet_bringsItsParentsByKey() {
        var withFather = pets(Language.EN_US)
                .fetch(new PetCriteria().withFatherId(Criterion::isNotNull), 0, 1)
                .get(0);
        assertNotNull(withFather.father()
                .id());
        var father = pets(Language.EN_US).fetchById(withFather.father()
                .id(), null);
        assertEquals(PetSex.M, father.sex());
        assertTrue("a year older at least", !father.birth()
                .isAfter(withFather.birth()
                        .minusDays(365)));
    }

    // :: Vaccines and notes

    @Test
    public void aVaccineCriterion_comparesDays() {
        var dueSoon = vaccines(Language.EN_US)
                .count(new VaccineCriteria().withNext(next -> next.le(today.plusDays(30))));
        var all = vaccines(Language.EN_US).count(new VaccineCriteria());
        assertTrue(dueSoon > 0 && dueSoon < all);
    }

    @Test
    public void aMedicalNote_isWrittenInTheLanguage_byItsVet() {
        rolledBack(_ -> {
            // the seed's notes depend on its day: the count is the one inserted more
            var before = notes(Language.EN_US).count(new MedicalNoteCriteria()
                    .withPetId(1L)
                    .withVetId(3L));
            var note = new MedicalNote()
                    .withPet(new Pet().withId(1L))
                    .withDate(today.atTime(14, 30))
                    .withVet(new User().withId(3L))
                    .withHtml("<p>Pele saudável.</p>");
            assertTrue(notes(Language.PT_BR).insert(note));
            var projection = notes(Language.PT_BR).newProjection()
                    .withVet(new User()
                            .withId(PV.i64)
                            .withName(PV.str));
            var read = notes(Language.IT_IT).fetchById(note.id(), projection);
            assertEquals("a new record fills the default too", "<p>Pele saudável.</p>", read.html());
            assertEquals("Carla Menezes", read.vet()
                    .name());
            assertEquals(today.atTime(14, 30), read.date());
            assertEquals(before + 1, notes(Language.EN_US).count(new MedicalNoteCriteria()
                    .withPetId(1L)
                    .withVetId(3L)));
        });
    }
}
