package br.com.wdc.petshop.tests;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.domain.exception.ConstraintViolationException;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.PetshopTransactions;
import br.com.wdc.petshop.domain.breed.Breed;
import br.com.wdc.petshop.domain.breed.BreedCriteria;
import br.com.wdc.petshop.domain.breed.BreedRepository;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.species.SpeciesCriteria;
import br.com.wdc.petshop.domain.species.SpeciesRepository;
import br.com.wdc.petshop.i18n.PetshopMessages.Language;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/** The species and the breeds: the seed's taxonomy, read and written in each language. */
public class TaxonomyRepositoryTest {

    private static final LocalDate DAY = LocalDate.of(2026, 1, 15);

    private static final PetshopAmbient EN = PetshopAmbient.of(Language.EN_US, DAY);

    private static final PetshopAmbient PT = PetshopAmbient.of(Language.PT_BR, DAY);

    private static final PetshopAmbient IT = PetshopAmbient.of(Language.IT_IT, DAY);

    private static TestServer server;

    @BeforeClass
    public static void start() throws Exception {
        server = new TestServer();
    }

    @AfterClass
    public static void stop() throws Exception {
        server.close();
    }

    private static SpeciesRepository species(PetshopAmbient ambient) {
        return SpeciesRepository.BEAN.get()
                .with(ambient);
    }

    private static BreedRepository breeds(PetshopAmbient ambient) {
        return BreedRepository.BEAN.get()
                .with(ambient);
    }

    /** Runs {@code work} in a transaction that is rolled back: a test's writes leave nothing. */
    private static void rolledBack(Consumer<Void> work) {
        PetshopTransactions.BEAN.get()
                .required(tx -> {
                    tx.setRollbackOnly();
                    work.accept(null);
                });
    }

    // :: The seed

    @Test
    public void theSeedHasTheSixSpecies_inTheirOrder_andTheirBreeds() {
        var all = species(EN).fetch(new SpeciesCriteria());
        assertEquals(List.of("dog", "cat", "bird", "rodent", "reptile", "fish"), all.stream()
                .map(Species::id)
                .toList());
        assertEquals(126, breeds(EN).count(new BreedCriteria()));
    }

    // :: Reading in a language

    @Test
    public void aTranslatedName_isReadInTheAmbientsLanguage() {
        assertEquals("Dog", species(EN).fetchById("dog", null)
                .name());
        assertEquals("Cão", species(PT).fetchById("dog", null)
                .name());
        assertEquals("Cane", species(IT).fetchById("dog", null)
                .name());

        // the dogs' mixed breeds: a group, and each breed of it, translated
        var mixed = breeds(PT).fetch(new BreedCriteria()
                .withSpeciesId("dog")
                .withGroup("Sem raça definida"));
        assertEquals(List.of("SRD pequeno", "SRD médio", "SRD grande"), mixed.stream()
                .map(Breed::name)
                .toList());
        assertEquals("Mixed breed medium", breeds(EN).fetchById(59L, null)
                .name());
    }

    @Test
    public void aCriterionComparesInTheAmbientsLanguage() {
        assertEquals(1, species(PT).count(new SpeciesCriteria().withName("Gato")));
        assertEquals(0, species(EN).count(new SpeciesCriteria().withName("Gato")));
        assertEquals(1, species(IT).count(new SpeciesCriteria().withName(name -> name.containing("ccell"))));
    }

    @Test
    public void aBreed_bringsItsSpeciesKey_andTheRestWhenAskedFor() {
        var first = breeds(EN).fetchById(1L, null);
        assertEquals("Shih Tzu", first.name());
        assertEquals("Companion", first.group());
        assertEquals(AnimalSize.S, first.size());
        assertEquals("dog", first.species()
                .id());
        assertNull("the species' name is not asked for by default", first.species()
                .name());

        var withSpecies = breeds(PT).fetchById(1L, new Breed()
                .withId(PV.i64)
                .withSpecies(new Species()
                        .withId(PV.str)
                        .withName(PV.str)));
        assertEquals("the child reads in the parent's language", "Cão", withSpecies.species()
                .name());
    }

    @Test
    public void aSpecies_bringsItsBreedsByKey_whenAskedFor() {
        var fish = species(IT).fetchById("fish", new Species()
                .withId(PV.str)
                .withBreeds(PV.singletonList(new Breed()
                        .withId(PV.i64)
                        .withName(PV.str), new BreedCriteria())));
        assertFalse(fish.breeds()
                .isEmpty());
        var ids = fish.breeds()
                .stream()
                .map(Breed::id)
                .toList();
        assertEquals("by key", ids.stream()
                .sorted()
                .toList(), ids);
    }

    // :: Writing in a language

    @Test
    public void aNewRecord_writesTheLanguagesColumn_andTheDefault() {
        rolledBack(_ -> {
            assertTrue(species(PT).insert(new Species()
                    .withId("ferret")
                    .withName("Furão")));
            assertEquals("Furão", species(PT).fetchById("ferret", null)
                    .name());
            assertEquals("the default column, so English does not see it empty", "Furão", species(EN)
                    .fetchById("ferret", null)
                    .name());
            assertEquals("Furão", species(IT).fetchById("ferret", null)
                    .name());
        });
    }

    @Test
    public void anUpdate_writesTheLanguagesColumnOnly() {
        rolledBack(_ -> {
            var dog = species(IT).fetchById("dog", null);
            assertTrue(species(IT).update(new Species()
                    .withId("dog")
                    .withName("Cagnolino"), dog));
            assertEquals("Cagnolino", species(IT).fetchById("dog", null)
                    .name());
            assertEquals("Dog", species(EN).fetchById("dog", null)
                    .name());
            assertEquals("Cão", species(PT).fetchById("dog", null)
                    .name());
            assertFalse("the same name again is no change", species(IT).update(new Species()
                    .withId("dog")
                    .withName("Cagnolino"),
                    new Species()
                            .withId("dog")
                            .withName("Cagnolino")));
        });
    }

    @Test
    public void aNewBreed_takesTheNextKey() {
        rolledBack(_ -> {
            var breed = new Breed()
                    .withSpecies(new Species().withId("cat"))
                    .withGroup("Doméstico")
                    .withName("Gato do mato")
                    .withSize(AnimalSize.M);
            assertTrue(breeds(PT).insert(breed));
            assertTrue("after the seed's (a sequence is not rolled back)", breed.id() > 126);
            var read = breeds(EN).fetchById(breed.id(), null);
            assertEquals("Gato do mato", read.name());
            assertEquals("cat", read.species()
                    .id());
        });
    }

    @Test
    public void aDelete_namesItsRecordByKey() {
        var species = species(EN);
        var dogs = new SpeciesCriteria().withName("Dog");
        assertThrows(InvalidRequestException.class, () -> species.delete(dogs));
        var breeds = breeds(EN);
        var ofDogs = new BreedCriteria().withSpeciesId("dog");
        assertThrows(InvalidRequestException.class, () -> breeds.delete(ofDogs));
        rolledBack(_ -> {
            var unused = new Breed()
                    .withSpecies(new Species().withId("fish"))
                    .withGroup("Other")
                    .withName("Betta")
                    .withSize(AnimalSize.S);
            breeds(EN).insert(unused);
            assertEquals(1, breeds(EN).delete(new BreedCriteria().withBreedId(unused.id())));
            assertNull(breeds(EN).fetchById(unused.id(), null));
        });
        // a breed with pets stays: the pets reference it
        assertThrows(ConstraintViolationException.class, () -> rolledBack(_ -> breeds(EN).delete(
                new BreedCriteria().withBreedId(1L))));
        assertEquals("Shih Tzu", breeds(EN).fetchById(1L, null)
                .name());
    }

    @Test
    public void theBeansRepository_answersInTheDefaultLanguage() {
        assertEquals(Language.DEFAULT, SpeciesRepository.BEAN.get()
                .ambient()
                .language());
        assertEquals("Cat", SpeciesRepository.BEAN.get()
                .fetchById("cat", null)
                .name());
    }
}
