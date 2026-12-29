package br.com.wdc.petshop.tests;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.PetshopTransactions;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.filerecord.FileRecordRepository;
import br.com.wdc.petshop.domain.filerecord.FileStore;
import br.com.wdc.petshop.domain.filerecord.StoredContent;
import br.com.wdc.petshop.domain.medicalnote.MedicalNote;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteAttachment;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteCriteria;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteRepository;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetPhoto;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.i18n.PetshopMessages.Language;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/** The stored files: their contents, a pet's photos and main photo, a medical note's attachments. */
public class FilesRepositoryTest {

    private static TestServer server;

    @BeforeClass
    public static void start() throws Exception {
        server = new TestServer();
    }

    @AfterClass
    public static void stop() throws Exception {
        server.close();
    }

    private static PetshopAmbient en() {
        return PetshopAmbient.of(Language.EN_US, LocalDate.now());
    }

    private static void rolledBack(Consumer<Void> work) {
        PetshopTransactions.BEAN.get()
                .required(tx -> {
                    tx.setRollbackOnly();
                    work.accept(null);
                });
    }

    /** A file record and its content, as an upload stores them. */
    private static FileRecord stored(String name, byte[] data) {
        var file = new FileRecord()
                .withName(name)
                .withType("image/png")
                .withSize(data.length)
                .withCreatedAt(LocalDateTime.of(2026, 1, 2, 10, 0))
                .withUser(new User().withId(1L));
        FileRecordRepository.BEAN.get()
                .insert(file);
        FileStore.BEAN.get()
                .put(new StoredContent(file.id(), file.type(), data));
        return file;
    }

    @Test
    public void aContent_isStored_writtenAgain_andRemoved() {
        rolledBack(_ -> {
            var store = FileStore.BEAN.get();
            var file = stored("rex.png", new byte[] { 1, 2, 3 });
            assertArrayEquals(new byte[] { 1, 2, 3 }, store.get(file.id())
                    .data());
            store.put(new StoredContent(file.id(), "image/jpeg", new byte[] { 9 }));
            var again = store.get(file.id());
            assertEquals("image/jpeg", again.type());
            assertArrayEquals(new byte[] { 9 }, again.data());
            assertTrue(store.remove(file.id()));
            assertNull(store.get(file.id()));
            assertFalse(store.remove(file.id()));
        });
    }

    @Test
    public void aPet_bringsItsPhotos_andItsMainPhoto() {
        rolledBack(_ -> {
            var pets = PetRepository.BEAN.get()
                    .with(en());
            var projection = pets.newProjection()
                    .withMainPhoto(new FileRecord()
                            .withId(PV.i64)
                            .withName(PV.str))
                    .withPhotos(PV.singletonList(new PetPhoto()
                            .withPosition(PV.i32)
                            .withFile(new FileRecord()
                                    .withId(PV.i64)
                                    .withName(PV.str)),
                            null));
            var before = pets.fetchById(1L, projection);
            assertNull("the seed stores none", before.mainPhoto());
            assertTrue(before.photos()
                    .isEmpty());

            var a = stored("a.png", new byte[] { 1 });
            var b = stored("b.png", new byte[] { 2 });
            var withPhotos = pets.fetchById(1L, projection)
                    .withMainPhoto(b)
                    .withPhotos(List.of(new PetPhoto().withFile(a), new PetPhoto().withFile(b)));
            assertTrue(pets.update(withPhotos, before, projection));
            var after = pets.fetchById(1L, projection);
            assertEquals("b.png", after.mainPhoto()
                    .name());
            assertEquals(List.of("a.png", "b.png"), after.photos()
                    .stream()
                    .map(photo -> photo.file()
                            .name())
                    .toList());
            assertEquals("by the key alone", b.id(), pets.fetchById(1L, null)
                    .mainPhoto()
                    .id());

            var one = pets.fetchById(1L, projection)
                    .withPhotos(List.of(after.photos()
                            .get(1)));
            assertTrue(pets.update(one, after, projection));
            assertEquals(1, pets.fetchById(1L, projection)
                    .photos()
                    .size());
        });
    }

    @Test
    public void aNewPetWithPhotos_isWritten_andDeletedWithThem() {
        rolledBack(_ -> {
            var pets = PetRepository.BEAN.get()
                    .with(en());
            var photo = stored("new.png", new byte[] { 7 });
            var pet = pets.fetchById(1L, null)
                    .withId(null)
                    .withFather(null)
                    .withMother(null)
                    .withMainPhoto(photo)
                    .withPhotos(List.of(new PetPhoto().withFile(photo)));
            assertTrue(pets.insert(pet));
            var projection = pets.newProjection()
                    .withPhotos(PV.singletonList(new PetPhoto().withFile(new FileRecord().withId(PV.i64)), null));
            assertEquals(photo.id(), pets.fetchById(pet.id(), projection)
                    .photos()
                    .get(0)
                    .file()
                    .id());
            assertEquals(1, pets.delete(new PetCriteria().withPetId(pet.id())));
            assertArrayEquals("the file stays: the caller removes it", new byte[] { 7 }, FileStore.BEAN.get()
                    .get(photo.id())
                    .data());
        });
    }

    @Test
    public void aNote_bringsItsAttachments_andGoesWithThem() {
        rolledBack(_ -> {
            var notes = MedicalNoteRepository.BEAN.get()
                    .with(en());
            var exam = stored("exam.pdf", new byte[] { 4, 5 });
            var note = new MedicalNote()
                    .withPet(new Pet().withId(1L))
                    .withDate(LocalDateTime.of(2026, 1, 2, 11, 0))
                    .withVet(new User().withId(4L))
                    .withHtml("<p>Exam</p>")
                    .withAttachments(List.of(new MedicalNoteAttachment().withFile(exam)));
            assertTrue(notes.insert(note));
            var projection = notes.newProjection()
                    .withAttachments(PV.singletonList(new MedicalNoteAttachment()
                            .withPosition(PV.i32)
                            .withFile(new FileRecord()
                                    .withId(PV.i64)
                                    .withName(PV.str)),
                            null));
            var read = notes.fetchById(note.id(), projection);
            assertEquals("exam.pdf", read.attachments()
                    .get(0)
                    .file()
                    .name());
            var xray = stored("xray.png", new byte[] { 6 });
            var more = notes.fetchById(note.id(), projection)
                    .withAttachments(List.of(read.attachments()
                            .get(0), new MedicalNoteAttachment().withFile(xray)));
            assertTrue(notes.update(more, read, projection));
            assertEquals(2, notes.fetchById(note.id(), projection)
                    .attachments()
                    .size());
            assertEquals(1, notes.delete(new MedicalNoteCriteria().withNoteId(note.id())));
        });
    }
}
