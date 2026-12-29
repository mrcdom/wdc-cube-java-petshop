package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ActionRunner;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.customer.CustomerCreate;
import br.com.wdc.petshop.api.customer.CustomerDelete;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerFields;
import br.com.wdc.petshop.api.file.FileCreate;
import br.com.wdc.petshop.api.file.FileGet;
import br.com.wdc.petshop.api.file.FileStructs;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.file.FileStructs.NewFile;
import br.com.wdc.petshop.api.pet.BreedQuery;
import br.com.wdc.petshop.api.pet.MedicalNoteCreate;
import br.com.wdc.petshop.api.pet.MedicalNoteCreate.NewMedicalNote;
import br.com.wdc.petshop.api.pet.MedicalNoteQuery;
import br.com.wdc.petshop.api.pet.PedigreeGet;
import br.com.wdc.petshop.api.pet.PetCreate;
import br.com.wdc.petshop.api.pet.PetDelete;
import br.com.wdc.petshop.api.pet.PetFacetsGet;
import br.com.wdc.petshop.api.pet.PetFacetsGet.SizeCount;
import br.com.wdc.petshop.api.pet.PetFacetsGet.SpeciesCount;
import br.com.wdc.petshop.api.pet.PetGet;
import br.com.wdc.petshop.api.pet.PetImageGet;
import br.com.wdc.petshop.api.pet.PetPhotoCreate;
import br.com.wdc.petshop.api.pet.PetQuery;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.pet.PetStructs.PetFields;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetStructs.PetSort;
import br.com.wdc.petshop.api.pet.PetStructs.Sex;
import br.com.wdc.petshop.api.pet.PetStructs.VaccineFields;
import br.com.wdc.petshop.api.pet.PetStructs.VaccineRow;
import br.com.wdc.petshop.api.pet.PetStructs.Weighing;
import br.com.wdc.petshop.api.pet.PetUpdate;
import br.com.wdc.petshop.api.pet.SpeciesQuery;
import br.com.wdc.petshop.api.pet.SpeciesQuery.SpeciesRow;
import br.com.wdc.petshop.api.pet.VaccineQuery;
import br.com.wdc.petshop.api.pet.VaccineReplace;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/** The subjects {@code pet} and {@code file}'s actions, as each profile runs them, on a server of their own. */
public class PetActionsTest {

    /** The smallest PNG: one transparent pixel. */
    static final byte[] PNG = java.util.Base64.getDecoder()
            .decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII=");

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

    /** The fields of {@code row}, as a change that keeps everything writes them. */
    static PetFields fieldsOf(PetRow row) {
        return new PetFields(row.customerId(), row.name(), row.speciesId(), row.breedId(), row.size(), row.sex(), row
                .coat(), row.birth(), row.neutered(), row.allergies(), row.weights(), row.photos()
                        .stream()
                        .map(FileSummary::id)
                        .toList(),
                row.mainPhotoId(), row.fatherId(), row.motherId());
    }

    private static PetFields newPet(long customerId, String name) {
        return new PetFields(customerId, name, "dog", null, AnimalSize.M, Sex.F, "Fawn", "2024-03-10", false, "", List.of(
                new Weighing("2025-01-10", 12_000), new Weighing("2024-06-01", 8_000)), List.of(), null, null, null);
    }

    // :: The list

    @Test
    public void theList_filtersBySpeciesSizeAndCustomer_searches_andSorts() {
        var actions = as("bruno");
        var cats = actions.run(new PetQuery()
                .withSpeciesId("cat")
                .withAnimalSize(AnimalSize.S)
                .withSize(100))
                .page();
        assertFalse(cats.items()
                .isEmpty());
        assertTrue(cats.items()
                .stream()
                .allMatch(pet -> "cat".equals(pet.speciesId()) && pet.size() == AnimalSize.S));

        var bySize = actions.run(new PetQuery()
                .withSort(List.of(SortTerm.desc(PetSort.SIZE), SortTerm.asc(PetSort.NAME)))
                .withSize(5))
                .page()
                .items();
        assertEquals("the largest first", AnimalSize.XL, bySize.get(0)
                .size());
        var byBirth = actions.run(new PetQuery()
                .withSort(List.of(SortTerm.asc(PetSort.BIRTH)))
                .withSize(30))
                .page()
                .items();
        for (var i = 1; i < byBirth.size(); i++) {
            if (byBirth.get(i)
                    .birth() != null) {
                assertTrue(byBirth.get(i - 1)
                        .birth()
                        .compareTo(byBirth.get(i)
                                .birth()) <= 0);
            }
        }
        var first = byBirth.get(0);
        var ofCustomer = actions.run(new PetQuery().withCustomerId(first.customerId()))
                .page()
                .items();
        assertTrue(ofCustomer.stream()
                .allMatch(pet -> pet.customerId()
                        .equals(first.customerId())));
        var found = actions.run(new PetQuery().withSearch(first.name() + " " + first.customerName()
                .split(" ")[0]))
                .page()
                .items();
        assertTrue(found.stream()
                .anyMatch(pet -> pet.id()
                        .equals(first.id())));
    }

    @Test
    public void theFacets_countEachValue_withoutItsOwnFilter() {
        var actions = as("davi");
        var facets = actions.run(new PetFacetsGet()
                .withSpeciesId("dog")
                .withAnimalSize(AnimalSize.L))
                .facets();
        assertEquals(actions.run(new PetQuery()
                .withSpeciesId("dog")
                .withAnimalSize(AnimalSize.L)
                .withSize(1))
                .page()
                .totalItems(), facets.total());
        assertEquals(List.of(AnimalSize.S, AnimalSize.M, AnimalSize.L, AnimalSize.XL), facets.sizes()
                .stream()
                .map(SizeCount::size)
                .toList());
        assertEquals("the sizes under the species alone", actions.run(new PetQuery()
                .withSpeciesId("dog")
                .withSize(1))
                .page()
                .totalItems()
                .intValue(), facets.sizes()
                        .stream()
                        .mapToInt(SizeCount::count)
                        .sum());
        assertEquals(6, facets.species()
                .size());
        assertEquals("the species under the size alone", actions.run(new PetQuery()
                .withAnimalSize(AnimalSize.L)
                .withSize(1))
                .page()
                .totalItems()
                .intValue(), facets.species()
                        .stream()
                        .mapToInt(SpeciesCount::count)
                        .sum());
    }

    // :: The registration

    @Test
    public void aPet_isRegistered_changed_andDeleted_byWhoMay() {
        var groomer = as("davi");
        assertFails(Api.Error.FORBIDDEN, () -> groomer.run(new PetCreate().withFields(newPet(1L, "Pipoca"))));

        var vet = as("carla");
        var pet = vet.run(new PetCreate().withFields(newPet(1L, "  Pipoca ")))
                .pet();
        assertEquals("Pipoca", pet.name());
        assertEquals(List.of("2024-06-01", "2025-01-10"), pet.weights()
                .stream()
                .map(Weighing::date)
                .toList());
        assertEquals("Fawn", pet.coat());
        assertTrue(pet.photos()
                .isEmpty());

        var breed = vet.run(new BreedQuery().withSpeciesId("dog"))
                .breeds()
                .get(0);
        var fields = fieldsOf(pet);
        var changed = vet.run(new PetUpdate()
                .withPetId(pet.id())
                .withFields(new PetFields(fields.customerId(), "Pipoca Doce", fields.speciesId(), breed.id(), AnimalSize.S,
                        fields.sex(), fields.coat(), fields.birth(), true, "Frango", List.of(), List.of(), null, null,
                        null)))
                .pet();
        assertEquals("Pipoca Doce", changed.name());
        assertEquals(breed.name(), changed.breedName());
        assertTrue(changed.neutered());
        assertTrue(changed.weights()
                .isEmpty());

        assertFails(Api.Error.FORBIDDEN, () -> vet.run(new PetDelete().withPetId(pet.id())));
        var receptionist = as("bruno");
        receptionist.run(new PetDelete().withPetId(pet.id()));
        assertFails(PetStructs.Error.PET_NOT_FOUND, () -> receptionist.run(new PetGet().withPetId(pet.id())));
    }

    @Test
    public void aRegistration_isChecked_fieldByField() {
        var actions = as("ana");
        var base = newPet(1L, "Rex");
        var cat = actions.run(new PetQuery()
                .withSpeciesId("cat")
                .withSize(1))
                .page()
                .items()
                .get(0);
        var catBreed = actions.run(new BreedQuery().withSpeciesId("cat"))
                .breeds()
                .get(0);
        record Case(PetStructs.Error error, PetFields fields) {
        }
        var cases = new ArrayList<Case>();
        cases.add(new Case(PetStructs.Error.INVALID_NAME, with(base, "name", " ")));
        cases.add(new Case(PetStructs.Error.CUSTOMER_MISSING, with(base, "customerId", 999_999L)));
        cases.add(new Case(PetStructs.Error.SPECIES_MISSING, with(base, "speciesId", "dragon")));
        cases.add(new Case(PetStructs.Error.BREED_NOT_OF_SPECIES, with(base, "breedId", catBreed.id())));
        cases.add(new Case(PetStructs.Error.INVALID_SIZE, with(base, "size", null)));
        cases.add(new Case(PetStructs.Error.INVALID_SEX, with(base, "sex", null)));
        cases.add(new Case(PetStructs.Error.TEXT_TOO_LONG, with(base, "coat", "x".repeat(41))));
        cases.add(new Case(PetStructs.Error.INVALID_BIRTH, with(base, "birth", "2999-01-01")));
        cases.add(new Case(PetStructs.Error.INVALID_BIRTH, with(base, "birth", "ontem")));
        cases.add(new Case(PetStructs.Error.PARENT_INVALID, with(base, "fatherId", cat.id())));
        cases.add(new Case(PetStructs.Error.INVALID_WEIGHT, with(base, "weights", List.of(new Weighing("2025-01-01",
                0)))));
        cases.add(new Case(PetStructs.Error.PHOTO_NOT_OF_PET, with(base, "photoIds", List.of(1L))));
        for (var each : cases) {
            assertFails(each.error(), () -> actions.run(new PetCreate().withFields(each.fields())));
        }
        var ofACat = new PetCreate().withFields(with(base, "motherId", cat.id()));
        var parent = assertThrows(ApiException.class, () -> actions.run(ofACat));
        assertEquals("mother", parent.params()
                .get("parent"));
        assertEquals("F", parent.params()
                .get("sex"));
    }

    /** {@code fields} with one of them changed. */
    @SuppressWarnings("unchecked")
    private static PetFields with(PetFields f, String field, Object value) {
        return new PetFields(field.equals("customerId") ? (Long) value : f.customerId(), field.equals("name")
                ? (String) value
                : f.name(), field.equals("speciesId") ? (String) value : f.speciesId(), field.equals("breedId")
                        ? (Long) value
                        : f.breedId(), field.equals("size") ? (AnimalSize) value : f.size(), field.equals("sex")
                                ? (Sex) value
                                : f.sex(), field.equals("coat") ? (String) value : f.coat(), field.equals("birth")
                                        ? (String) value
                                        : f.birth(), f.neutered(), f.allergies(), field.equals("weights")
                                                ? (List<Weighing>) value
                                                : f.weights(), field.equals("photoIds") ? (List<Long>) value
                                                        : f.photoIds(), f.mainPhotoId(), field.equals("fatherId")
                                                                ? (Long) value
                                                                : f.fatherId(), field.equals("motherId")
                                                                        ? (Long) value
                                                                        : f.motherId());
    }

    @Test
    public void aPetWithVisits_isNotDeleted_andOneWithout_freesItsOffspring() {
        var actions = as("ana");
        // pet 2 has visits in the seed; pet 1 has none
        var visited = actions.run(new PetGet().withPetId(2L))
                .pet();
        assertFails(PetStructs.Error.PET_IN_USE, () -> actions.run(new PetDelete().withPetId(visited.id())));

        var mother = actions.run(new PetCreate().withFields(newPet(1L, "Mãe Nova")))
                .pet();
        var pup = actions.run(new PetCreate().withFields(with(newPet(1L, "Filhote"), "motherId", mother.id())))
                .pet();
        assertEquals("Mãe Nova", pup.motherName());
        assertEquals(1, actions.run(new PedigreeGet().withPetId(mother.id()))
                .pedigree()
                .children()
                .size());
        actions.run(new PetDelete().withPetId(mother.id()));
        assertNull(actions.run(new PetGet().withPetId(pup.id()))
                .pet()
                .motherId());
        actions.run(new PetDelete().withPetId(pup.id()));
    }

    @Test
    public void deletingACustomer_takesTheirPets_throughTheSameRule() {
        var actions = as("ana");
        var customer = actions.run(new CustomerCreate().withFields(new CustomerFields("Tutora Do Teste", "52998224725",
                List.of("11912345678"), "", "", "", null, false, 1L)))
                .customer();
        var pet = actions.run(new PetCreate().withFields(newPet(customer.id(), "Bolinha")))
                .pet();
        actions.run(new CustomerDelete().withCustomerId(customer.id()));
        assertFails(PetStructs.Error.PET_NOT_FOUND, () -> actions.run(new PetGet().withPetId(pet.id())));
    }

    // :: Photos and files

    @Test
    public void photos_areAdded_theFirstBecomesTheMain_andARemovalKeepsTheRest() {
        var groomer = as("davi");
        var pet = groomer.run(new PetGet().withPetId(5L))
                .pet();
        assertFails(FileStructs.Error.BAD_TYPE, () -> groomer.run(new PetPhotoCreate()
                .withPetId(pet.id())
                .withFiles(List.of(new NewFile("nota.pdf", "application/pdf", PNG)))));
        assertFails(FileStructs.Error.NO_FILE, () -> groomer.run(new PetPhotoCreate()
                .withPetId(pet.id())
                .withFiles(List.of())));
        var withPhotos = groomer.run(new PetPhotoCreate()
                .withPetId(pet.id())
                .withFiles(List.of(new NewFile("a.png", "image/png", PNG), new NewFile("b.png", "image/png", PNG))))
                .pet();
        assertEquals(2, withPhotos.photos()
                .size());
        assertEquals("the first is the main one", withPhotos.photos()
                .get(0)
                .id(), withPhotos.mainPhotoId());
        assertArrayEquals(PNG, groomer.run(new FileGet().withFileId(withPhotos.mainPhotoId()))
                .content());

        var vet = as("carla");
        var fields = fieldsOf(withPhotos);
        var second = withPhotos.photos()
                .get(1)
                .id();
        var kept = vet.run(new PetUpdate()
                .withPetId(pet.id())
                .withFields(new PetFields(fields.customerId(), fields.name(), fields.speciesId(), fields.breedId(),
                        fields.size(), fields.sex(), fields.coat(), fields.birth(), fields.neutered(), fields
                                .allergies(),
                        fields.weights(), List.of(second), withPhotos.mainPhotoId(), fields.fatherId(), fields
                                .motherId())))
                .pet();
        assertEquals(1, kept.photos()
                .size());
        assertNull("the main one went with its photo", kept.mainPhotoId());
        assertFails(FileStructs.Error.FILE_NOT_FOUND, () -> vet.run(new FileGet().withFileId(999_999L)));
    }

    @Test
    public void files_areStored_ofTheAcceptedTypes_andSizes() {
        var actions = as("elisa");
        var stored = actions.run(new FileCreate().withFiles(List.of(new NewFile("exame.txt", "text/plain", "ok"
                .getBytes(StandardCharsets.UTF_8)))))
                .files();
        assertEquals("exame.txt", stored.get(0)
                .name());
        assertEquals(2, stored.get(0)
                .size()
                .intValue());
        assertFails(FileStructs.Error.BAD_TYPE, () -> actions.run(new FileCreate().withFiles(List.of(new NewFile(
                "virus.exe", "application/x-msdownload", PNG)))));
        var tooBig = new FileCreate().withFiles(List.of(new NewFile("grande.pdf", "application/pdf",
                new byte[FileStructs.MAX_BYTES + 1])));
        var big = assertThrows(ApiException.class, () -> actions.run(tooBig));
        assertEquals(FileStructs.Error.TOO_LARGE.code(), big.code());
        assertEquals("grande.pdf", big.params()
                .get("name"));
    }

    // :: The record's tabs

    @Test
    public void vaccines_areReplaced_asAWholeList() {
        var receptionist = as("bruno");
        var pet = receptionist.run(new PetCreate().withFields(newPet(1L, "Vacinado")))
                .pet();
        var first = receptionist.run(new VaccineReplace()
                .withPetId(pet.id())
                .withVaccines(List.of(new VaccineFields(null, "V10", "2025-01-10", "L123", "2026-01-10"),
                        new VaccineFields(null, "Raiva", "2025-03-01", "", null))))
                .vaccines();
        assertEquals("the most recent first", List.of("Raiva", "V10"), first.stream()
                .map(VaccineRow::name)
                .toList());
        var v10 = first.get(1);
        var second = receptionist.run(new VaccineReplace()
                .withPetId(pet.id())
                .withVaccines(List.of(new VaccineFields(v10.id(), "V10", "2025-01-10", "L124", null))))
                .vaccines();
        assertEquals(1, second.size());
        assertEquals(v10.id(), second.get(0)
                .id());
        assertEquals("L124", second.get(0)
                .batch());
        assertFails(PetStructs.Error.VACCINE_NEXT_BEFORE, () -> receptionist.run(new VaccineReplace()
                .withPetId(pet
                        .id())
                .withVaccines(List.of(new VaccineFields(null, "V8", "2025-02-01", "", "2025-01-01")))));
        assertFails(PetStructs.Error.VACCINE_NOT_OF_PET, () -> receptionist.run(new VaccineReplace()
                .withPetId(pet
                        .id())
                .withVaccines(List.of(new VaccineFields(1L, "V8", "2025-02-01", "", null)))));
        assertFails(PetStructs.Error.INVALID_VACCINE, () -> receptionist.run(new VaccineReplace()
                .withPetId(pet.id())
                .withVaccines(List.of(new VaccineFields(null, "", "2025-02-01", "", null)))));
        assertEquals(1, receptionist.run(new VaccineQuery().withPetId(pet.id()))
                .vaccines()
                .size());
        receptionist.run(new PetDelete().withPetId(pet.id()));
    }

    @Test
    public void theMedicalRecord_isWrittenByAVet_sanitized_withItsAttachments() {
        var receptionist = as("bruno");
        assertFails(PetStructs.Error.VET_ONLY, () -> receptionist.run(new MedicalNoteCreate()
                .withPetId(2L)
                .withNote(new NewMedicalNote("<p>Oi</p>", List.of()))));

        var vet = as("carla");
        var file = vet.run(new FileCreate().withFiles(List.of(new NewFile("raio-x.png", "image/png", PNG))))
                .files()
                .get(0);
        var note = vet.run(new MedicalNoteCreate()
                .withPetId(2L)
                .withNote(new NewMedicalNote("<p onclick=\"x()\">Otite <b>leve</b></p><script>alert(1)</script>"
                        + "<a href=\"javascript:alert(1)\">x</a>", List.of(file.id()))))
                .note();
        assertEquals("a link with no safe address keeps only its text", "<p>Otite <b>leve</b></p>x", note.html());
        assertEquals("Carla Menezes", note.vetName());
        assertEquals(List.of("raio-x.png"), note.attachments()
                .stream()
                .map(FileSummary::name)
                .toList());
        var notes = vet.run(new MedicalNoteQuery().withPetId(2L))
                .notes();
        assertEquals("the most recent first", note.id(), notes.get(0)
                .id());
        assertFails(PetStructs.Error.INVALID_NOTE, () -> vet.run(new MedicalNoteCreate()
                .withPetId(2L)
                .withNote(new NewMedicalNote("<script>x</script>", List.of()))));
        assertFails(PetStructs.Error.ATTACHMENT_MISSING, () -> vet.run(new MedicalNoteCreate()
                .withPetId(2L)
                .withNote(new NewMedicalNote("<p>x</p>", List.of(999_999L)))));
    }

    @Test
    public void thePedigree_bringsThreeGenerations_andTheOffspring() {
        var actions = as("carla");
        var pedigree = actions.run(new PedigreeGet().withPetId(264L))
                .pedigree();
        assertEquals(264L, pedigree.pet()
                .id()
                .longValue());
        assertNotNull(pedigree.pet()
                .father());
        assertEquals(61L, pedigree.pet()
                .father()
                .id()
                .longValue());
        assertFalse(pedigree.children()
                .isEmpty());
        assertFails(PetStructs.Error.PET_NOT_FOUND, () -> actions.run(new PedigreeGet().withPetId(999_999L)));
    }

    @Test
    public void theSpeciesAndBreeds_comeByName_withTheirCounts() {
        var actions = as("davi");
        var species = actions.run(new SpeciesQuery())
                .species();
        assertEquals(6, species.size());
        assertEquals(3600, species.stream()
                .mapToInt(SpeciesRow::petCount)
                .sum());
        var dogs = actions.run(new BreedQuery().withSpeciesId("dog"))
                .breeds();
        assertEquals(species.stream()
                .filter(each -> each.id()
                        .equals("dog"))
                .findFirst()
                .orElseThrow()
                .breedCount()
                .intValue(), dogs.size());
        assertTrue(dogs.stream()
                .allMatch(each -> "dog".equals(each.speciesId())));
    }

    @Test
    public void thePortrait_isAnSvg_theSameForTheSamePetAndVariant() {
        var actions = as("elisa");
        var one = new String(actions.run(new PetImageGet().withPetId(1L))
                .image(), StandardCharsets.UTF_8);
        assertTrue(one.startsWith("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 240 240\""));
        assertEquals(one, new String(actions.run(new PetImageGet().withPetId(1L))
                .image(), StandardCharsets.UTF_8));
        assertNotEquals(one, new String(actions.run(new PetImageGet()
                .withPetId(1L)
                .withVariant(1))
                .image(), StandardCharsets.UTF_8));
        assertFails(PetStructs.Error.PET_NOT_FOUND, () -> actions.run(new PetImageGet().withPetId(999_999L)));
    }
}
