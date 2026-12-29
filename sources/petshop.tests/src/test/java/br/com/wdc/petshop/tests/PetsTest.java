package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.List;

import br.com.wdc.framework.cube.UndoProbe;
import br.com.wdc.petshop.api.pet.PetDelete;
import br.com.wdc.petshop.api.pet.PetGet;
import br.com.wdc.petshop.api.pet.PetQuery;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.pet.PetStructs.Sex;
import br.com.wdc.petshop.domain.PetshopTransactions;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.species.SpeciesCriteria;
import br.com.wdc.petshop.domain.species.SpeciesRepository;
import br.com.wdc.petshop.presentation.component.customerpicker.CustomerPickerScope;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailScope;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailTab;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerPetsTabScope;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.pet.CustomerPetKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordScope;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetTab;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetDataTabScope;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetNotesTabScope;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetPedigreeTabScope;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetPhotosTabScope;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetSummaryTabScope;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetSummaryTabScope.VaccineSummary;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetVaccinesTabScope;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetVaccinesTabScope.VaccineStatus;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetWeightTabScope;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.PetLayout;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.detail.PetDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.list.PetListKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.list.PetListPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.list.PetListScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/** The pets' section and the pet petRecord, in both its places, on a test host over a server of their own. */
public class PetsTest {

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

    @Before
    public void start() {
        this.app = new PetshopTestApplication();
    }

    @After
    public void stop() {
        this.app.release();
    }

    // :: The list

    @Test
    public void theList_filtersBySpeciesAndSize_andSwitchesItsView_withoutLoadingAgain() {
        signIn("bruno");
        this.app.flip("pets");
        assertSame(PetListKeys.PLACE, this.app.lastPlace());
        var list = list();
        assertEquals(PetListPresenter.PAGE_SIZE, list.pets.get()
                .size());
        assertNotNull("each card has its picture", list.pets.get()
                .get(0).picture);
        assertEquals(6, list.speciesCounts.get()
                .size());
        assertEquals(List.of("S", "M", "L", "XL"), list.sizeCounts.get()
                .stream()
                .map(each -> each.code)
                .toList());

        list.onSpecies.run("cat");
        list.onSize.run(AnimalSize.S);
        assertEquals("pets-list?pe-species=cat&pe-size=s", address());
        assertTrue(list.pets.get()
                .stream()
                .allMatch(pet -> "cat".equals(pet.speciesId) && pet.size == AnimalSize.S));
        var shown = list.pets.get();
        list.onView.run(PetLayout.GRID);
        assertEquals("pets-list?pe-species=cat&pe-size=s&pe-view=grid", address());
        assertSame("the same page: nothing loaded again", shown, list.pets.get());

        list.onClearFilters.run();
        assertEquals("the view stays", "pets-list?pe-view=grid", address());
        list.onPage.run(2);
        assertEquals(Integer.valueOf(2), list.page.get());
    }

    @Test
    public void aCard_opensTheRecord_atOnce_andItsTabs_shareOneEntry() {
        signIn("carla");
        this.app.flip("pets-list?pe-species=dog");
        var card = list().pets.get()
                .get(0);
        list().onOpen.run(card.id);
        assertSame(PetDetailKeys.PLACE, this.app.lastPlace());
        assertEquals("pets-detail?pe-species=dog&pf-pet=" + card.id, address());
        var petRecord = petRecord();
        assertEquals(card.name, petRecord.header.get().name);
        var summary = (PetSummaryTabScope) petRecord.tabBody.get();
        assertEquals(card.name, summary.pet.get().name);
        assertTrue(List.of(VaccineSummary.NEXT, VaccineSummary.NONE, VaccineSummary.NO_PENDING)
                .contains(summary.vaccines.get()));
        var entries = this.app.host.history()
                .entries()
                .size();

        petRecord.onSelectTab.run(PetTab.PEDIGREE);
        assertEquals("pets-detail?pe-species=dog&pf-pet=" + card.id + "&pf-tab=pedigree", address());
        var pedigree = (PetPedigreeTabScope) petRecord.tabBody.get();
        assertEquals(card.id, pedigree.tree.get().petId);
        assertEquals("the root's parents, known or not", 2, pedigree.tree.get().parents.size());
        petRecord.onSelectTab.run(PetTab.WEIGHT);
        petRecord.onSelectTab.run(PetTab.MEDICAL_NOTES);
        assertEquals("the tabs make no entry", entries, this.app.host.history()
                .entries()
                .size());

        petRecord.onBack.run();
        assertSame(PetListKeys.PLACE, this.app.lastPlace());
        assertEquals("pets-list?pe-species=dog", address());
    }

    // :: The species are data (D62)

    @Test
    public void aSpeciesOfTheDatabase_isOffered_andTaken_withNoCodeOfItsOwn() {
        PetshopTransactions.BEAN.get()
                .required(_ -> assertTrue(SpeciesRepository.BEAN.get()
                        .insert(new Species()
                                .withId("ferret")
                                .withName("Ferret"))));
        try {
            signIn("carla");
            var petId = newPetOf(1L, "Pipoca");
            this.app.flip("pets-detail?pf-pet=" + petId + "&pf-tab=data");
            var data = (PetDataTabScope) petRecord().tabBody.get();
            assertTrue(data.speciesOptions.get()
                    .stream()
                    .anyMatch(option -> "ferret".equals(option.id) && "Ferret".equals(option.name)));
            data.speciesId.input("ferret");
            assertEquals("ferret", data.speciesId.get());
            data.speciesId.input("unicorn");
            assertTrue("one the pet shop does not have: no breeds to choose (the save refuses it)", data.breeds.get()
                    .isEmpty());
            assertNull(data.breedId.get());
            this.app.flip("pets?pe-species=ferret");
            assertEquals("the address takes it", "pets-list?pe-species=ferret", address());
        } finally {
            PetshopTransactions.BEAN.get()
                    .required(_ -> SpeciesRepository.BEAN.get()
                            .delete(new SpeciesCriteria().withSpeciesId("ferret")));
        }
    }

    // :: The tabs

    @Test
    public void theDataTab_changesThePet_andTheHeaderFollows() {
        signIn("carla");
        var petId = newPetOf(1L, "Pipoca");
        this.app.flip("pets-detail?pf-pet=" + petId + "&pf-tab=data");
        var petRecord = petRecord();
        var data = (PetDataTabScope) petRecord.tabBody.get();
        assertEquals("Pipoca", data.name.get());
        assertFalse(data.readOnly.get());
        data.name.input("Pipoca Doce");
        data.size.input(AnimalSize.S);
        assertTrue(data.dirty.get());
        data.onSave.run();
        assertEquals(0, data.error.code());
        assertEquals("Pipoca Doce", petRecord.header.get().name);
        assertEquals(AnimalSize.S, petRecord.header.get().size);

        data.birth.input(LocalDate.parse("2999-01-01"));
        assertNotNull(data.birth.error.get());
        data.onCancel.run();
        assertNull(data.birth.get());
    }

    @Test
    public void theVaccines_areEditedAsADraft_andSavedWhole_theSummaryFollows() {
        signIn("bruno");
        var petId = newPetOf(1L, "Vacinado");
        this.app.flip("pets-detail?pf-pet=" + petId);
        var petRecord = petRecord();
        var summary = (PetSummaryTabScope) petRecord.tabBody.get();
        assertEquals(VaccineSummary.NONE, summary.vaccines.get());

        petRecord.onSelectTab.run(PetTab.VACCINES);
        var vaccines = (PetVaccinesTabScope) petRecord.tabBody.get();
        vaccines.onAdd.run();
        assertEquals("new", vaccines.editing.get());
        vaccines.onApply.run();
        assertNotNull("no name", vaccines.editError.get());
        vaccines.editName.input("V10");
        vaccines.editDate.input(LocalDate.parse("2025-01-10"));
        vaccines.editNext.input(LocalDate.parse("2025-01-01"));
        vaccines.onApply.run();
        assertNotNull("the next dose before", vaccines.editError.get());
        vaccines.editNext.input(LocalDate.parse("2999-01-10"));
        vaccines.onApply.run();
        assertNull(vaccines.editing.get());
        assertEquals(1, vaccines.rows.get()
                .size());
        assertEquals(VaccineStatus.UP_TO_DATE, vaccines.rows.get()
                .get(0).status);
        assertTrue(vaccines.dirty.get());
        vaccines.onSave.run();
        assertFalse(vaccines.dirty.get());
        assertNotNull("saved: it has its key", vaccines.rows.get()
                .get(0).id);
        assertEquals(VaccineSummary.NEXT, summary.vaccines.get());
        assertEquals("V10", summary.nextVaccine.get());

        vaccines.onDelete.run(vaccines.rows.get()
                .get(0).key);
        assertTrue(vaccines.rows.get()
                .isEmpty());
        vaccines.onDiscard.run();
        assertEquals(1, vaccines.rows.get()
                .size());
    }

    @Test
    public void aWeighing_isRecorded_inTheLanguagesWay() {
        signIn("carla");
        var petId = newPetOf(1L, "Pesado");
        this.app.flip("pets-detail?pf-pet=" + petId + "&pf-tab=weight");
        var weight = (PetWeightTabScope) petRecord().tabBody.get();
        var before = weight.points.get()
                .size();
        weight.newKg.input("abc");
        assertNotNull(weight.newKg.error.get());
        weight.newKg.input("12.5");
        weight.newDate.input(LocalDate.parse("2025-02-01"));
        weight.onAdd.run();
        assertEquals(0, weight.error.code());
        assertEquals(before + 1, weight.points.get()
                .size());
        assertTrue(weight.points.get()
                .stream()
                .anyMatch(point -> point.grams == 12_500 && point.date.equals("2025-02-01")));
        weight.onRemove.run(LocalDate.parse("2025-02-01"));
        assertEquals(before, weight.points.get()
                .size());
    }

    @Test
    public void photos_andAttachments_goOverTheChannel() throws Exception {
        signIn("carla");
        var petId = newPetOf(1L, "Fotogênico");
        this.app.flip("pets-detail?pf-pet=" + petId + "&pf-tab=photos");
        var petRecord = petRecord();
        var photos = (PetPhotosTabScope) petRecord.tabBody.get();
        var portrait = petRecord.header.get().picture;
        assertNotNull(photos.portrait.get());
        // a client's file is read off the turn of the actions: from here on, the test runs those calls
        this.app.host.hold();
        offTurn(() -> photos.onUpload.run(List.of(chosen("rex.png", "image/png", PetActionsTest.PNG))));
        assertFalse(photos.uploading.get());
        assertEquals(0, photos.error.code());
        assertEquals(1, photos.photos.get()
                .size());
        assertEquals(photos.photos.get()
                .get(0).id, photos.mainPhotoId.get());
        assertNotSame("the header shows the photo now", portrait, petRecord.header.get().picture);

        offTurn(() -> photos.onUpload.run(List.of(chosen("nota.pdf", "application/pdf", PetActionsTest.PNG))));
        assertEquals("apiError.file.badType", photos.error.message()
                .key());

        offTurn(() -> petRecord.onSelectTab.run(PetTab.MEDICAL_NOTES));
        var notes = (PetNotesTabScope) petRecord.tabBody.get();
        assertTrue(notes.canWrite.get());
        offTurn(() -> notes.onAttach.run(List.of(chosen("exame.pdf", "application/pdf", "%PDF-1.4".getBytes()))));
        assertEquals(1, notes.draftAttachments.get()
                .size());
        notes.draft.input("<p>Otite <b>leve</b></p>");
        offTurn(notes.onSave::run);
        assertEquals(0, notes.saveError.code());
        assertEquals("", notes.draft.get());
        assertEquals("<p>Otite <b>leve</b></p>", notes.notes.get()
                .get(0).html);
        assertEquals("exame.pdf", notes.notes.get()
                .get(0).attachments.get(0).name);
    }

    /** Runs {@code event}, then the calls it held off the turn of the actions, each on a thread of its own. */
    private void offTurn(Runnable event) throws InterruptedException {
        event.run();
        this.app.host.runAllHeld();
    }

    @Test
    public void aRelative_opensInTheSameRecord() {
        signIn("carla");
        // pet 264 has a father (61) and offspring in the seed
        this.app.flip("pets-detail?pf-pet=264&pf-tab=pedigree");
        var petRecord = petRecord();
        var pedigree = (PetPedigreeTabScope) petRecord.tabBody.get();
        var father = pedigree.tree.get().parents.get(0);
        assertEquals(61L, father.petId.longValue());
        pedigree.onOpenPet.run(father.petId);
        assertSame(PetDetailKeys.PLACE, this.app.lastPlace());
        assertEquals("pets-detail?pf-pet=61", address());
        assertEquals(PetTab.SUMMARY, petRecord.recordTab.get());
        assertEquals(61L, petRecord.header.get().id.longValue());
    }

    @Test
    public void aGroomer_seesTheRecord_andSendsPhotos_butChangesNothingElse() {
        signIn("davi");
        this.app.flip("pets-detail?pf-pet=5&pf-tab=data");
        var petRecord = petRecord();
        assertTrue(((PetDataTabScope) petRecord.tabBody.get()).readOnly.get());
        petRecord.onSelectTab.run(PetTab.PHOTOS);
        assertTrue(((PetPhotosTabScope) petRecord.tabBody.get()).canUpload.get());
        petRecord.onSelectTab.run(PetTab.MEDICAL_NOTES);
        assertFalse(((PetNotesTabScope) petRecord.tabBody.get()).canWrite.get());
    }

    // :: A new pet

    @Test
    public void aNewPet_fromTheList_choosesItsCustomer_andItsRecordOpensOnThePhotos() {
        signIn("bruno");
        this.app.flip("pets-list");
        list().onNew.run();
        assertSame(PetDetailKeys.PLACE, this.app.lastPlace());
        var petRecord = petRecord();
        assertNull(petRecord.petId.get());
        var data = (PetDataTabScope) petRecord.tabBody.get();
        assertTrue(data.isNew.get());
        assertNotNull("the customer is chosen here", data.customerPicker.get());
        data.name.input("Novato");
        data.onSave.run();
        assertNotNull(data.customerError.get());

        var picker = (CustomerPickerScope) data.customerPicker.get();
        picker.onSearch.run("silva");
        var customer = picker.options.get()
                .get(0);
        picker.onPick.run(customer.id);
        data.onSave.run();
        var petId = petRecord.petId.get();
        assertNotNull(petId);
        assertEquals(PetTab.PHOTOS, petRecord.recordTab.get());
        assertEquals("pets-detail?pf-pet=" + petId + "&pf-tab=photos", address());
        assertEquals(customer.id, petRecord.header.get().customerId);
        this.app.actions()
                .run(new PetDelete().withPetId(petId));
    }

    // :: Inside the customer's petRecord

    @Test
    public void inTheCustomersRecord_aPetOpensInPlaceOfTheTabs_andANewOneIsTheCustomers() {
        signIn("bruno");
        this.app.flip("customers-detail?cf-customer=1&cf-tab=pets");
        var detail = detail();
        var petsTab = (CustomerPetsTabScope) detail.tabBody.get();
        var count = petsTab.pets.get()
                .size();
        assertTrue(petsTab.canCreate.get());

        petsTab.onOpen.run(petsTab.pets.get()
                .get(0).id);
        assertSame(CustomerPetKeys.PLACE, this.app.lastPlace());
        var petRecord = (PetRecordScope) detail.child.get();
        assertNotNull("the pet petRecord, in place of the tabs", petRecord);
        assertFalse("the customer's petRecord is where it is", petRecord.canOpenCustomer.get());
        petRecord.onBack.run();
        assertSame(CustomerDetailKeys.PLACE, this.app.lastPlace());
        assertNull(detail.child.get());
        assertEquals(CustomerDetailTab.PETS, detail.tab.get());

        petsTab.onNew.run();
        petRecord = (PetRecordScope) detail.child.get();
        var data = (PetDataTabScope) petRecord.tabBody.get();
        assertNull("the customer is the record's", data.customerPicker.get());
        assertEquals(detail.card.get().name, data.customerName.get());
        data.name.input("Caçula");
        data.onSave.run();
        var petId = petRecord.petId.get();
        assertNotNull(petId);
        assertEquals("the Pets tab followed", count + 1, petsTab.pets.get()
                .size());
        assertEquals(1L, this.app.actions()
                .run(new PetGet().withPetId(petId))
                .pet()
                .customerId()
                .longValue());
        this.app.actions()
                .run(new PetDelete().withPetId(petId));
    }

    @Test
    public void theTrips_areUndoable() {
        var probe = UndoProbe.install(this.app);
        signIn("ana");
        this.app.flip("pets-list?pe-species=cat");
        list().onOpen.run(list().pets.get()
                .get(0).id);
        petRecord().onSelectTab.run(PetTab.VACCINES);
        petRecord().onBack.run();
        this.app.flip("customers-detail?cf-customer=1&cf-tab=pets");
        var petsTab = (CustomerPetsTabScope) detail().tabBody.get();
        petsTab.onOpen.run(petsTab.pets.get()
                .get(0).id);
        ((PetRecordScope) detail().child.get()).onBack.run();
        probe.assertUndoable();
    }

    // :: Helpers

    private long newPetOf(long customerId, String name) {
        var row = this.app.actions()
                .run(new PetQuery()
                        .withCustomerId(customerId)
                        .withSize(1))
                .page()
                .items()
                .get(0);
        return this.app.actions()
                .run(new br.com.wdc.petshop.api.pet.PetCreate()
                        .withFields(new br.com.wdc.petshop.api.pet.PetStructs.PetFields(
                                customerId, name, row.speciesId(), null, AnimalSize.M, Sex.F, "", null, false, "",
                                List.of(), List.of(),
                                null, null, null)))
                .pet()
                .id();
    }

    private br.com.wdc.framework.cube.ChosenFile chosen(String name, String type, byte[] content) {
        return this.app.keepClientFile(name, type, content.length, () -> content);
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

    private PetListScope list() {
        return (PetListScope) shell().content.get();
    }

    private PetRecordScope petRecord() {
        return (PetRecordScope) shell().content.get();
    }

    private CustomerDetailScope detail() {
        return (CustomerDetailScope) shell().content.get();
    }
}
