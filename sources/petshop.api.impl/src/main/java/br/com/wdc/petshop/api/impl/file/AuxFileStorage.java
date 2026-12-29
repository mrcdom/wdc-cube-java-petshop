package br.com.wdc.petshop.api.impl.file;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.petshop.api.file.FileStructs;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.file.FileStructs.NewFile;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.filerecord.FileStore;
import br.com.wdc.petshop.domain.filerecord.StoredContent;
import br.com.wdc.petshop.domain.user.User;

/**
 * Stores files, the rule of the subject {@code file} (a note's attachments, a pet's photos): each of an accepted type
 * and of at most {@link FileStructs#MAX_BYTES}, its record by the caller, now, and its content in the store, in the
 * action's transaction. Shared on purpose: a pet's photos are stored by it.
 */
public final class AuxFileStorage {

    private AuxFileStorage() {
    }

    /** Stores {@code files}, each of one of {@code types}; their records, in the order sent. */
    public static List<FileRecord> store(List<NewFile> files, Set<String> types, ApiContext context) {
        if (files == null || files.isEmpty()) {
            throw new ApiException(FileStructs.Error.NO_FILE);
        }
        for (var file : files) {
            var type = file == null || file.type() == null ? "" : file.type();
            if (!types.contains(type)) {
                throw new ApiException(FileStructs.Error.BAD_TYPE, Map.of("type", type));
            }
            if (file.content() == null || file.content().length > FileStructs.MAX_BYTES) {
                throw new ApiException(FileStructs.Error.TOO_LARGE, Map.of("name", nameOf(file)));
            }
        }
        var userId = context.requireUser()
                .userId();
        var now = LocalDateTime.now(context.clock())
                .truncatedTo(ChronoUnit.SECONDS);
        var records = Repos.of(context)
                .files();
        var store = FileStore.BEAN.get();
        var stored = new ArrayList<FileRecord>();
        for (var file : files) {
            var saved = new FileRecord()
                    .withName(nameOf(file))
                    .withType(file.type())
                    .withSize(file.content().length)
                    .withCreatedAt(now)
                    .withUser(new User().withId(userId));
            records.insert(saved);
            store.put(new StoredContent(saved.id(), file.type(), file.content()));
            stored.add(saved);
        }
        return List.copyOf(stored);
    }

    /** A file's record as the actions answer it. */
    public static FileSummary summaryOf(FileRecord file) {
        return new FileSummary(file.id(), file.name() == null ? "" : file.name(), file.type() == null ? ""
                : file
                        .type(),
                file.size() == null ? 0 : file.size());
    }

    /** A file's name: the one sent, or "file" when it came without one; at most 200 letters. */
    private static String nameOf(NewFile file) {
        var name = file.name() == null || file.name()
                .isBlank() ? "file"
                        : file.name()
                                .strip();
        return name.length() > 200 ? name.substring(0, 200) : name;
    }
}
