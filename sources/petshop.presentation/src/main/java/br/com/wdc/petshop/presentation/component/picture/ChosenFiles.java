package br.com.wdc.petshop.presentation.component.picture;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.framework.cube.ChosenFile;
import br.com.wdc.framework.cube.ClientFileException;
import br.com.wdc.petshop.api.file.FileStructs;
import br.com.wdc.petshop.api.file.FileStructs.NewFile;
import br.com.wdc.petshop.presentation.PetshopApplication;

/**
 * The files the user chose, asked for on the turn of the actions and read off it (in a delivery), each up to the
 * largest file the server stores. A file the client could not send is the subject {@code file}'s refusal, by its name.
 */
public final class ChosenFiles {

    private record Read(ChosenFile file, ThrowingSupplier<byte[]> content) {
    }

    private final List<Read> reads;

    private ChosenFiles(List<Read> reads) {
        this.reads = reads;
    }

    /** Asks the client for {@code files}: on the turn of the actions. */
    public static ChosenFiles ask(PetshopApplication app, List<ChosenFile> files) {
        return new ChosenFiles(files.stream()
                .map(file -> new Read(file, app.clientFile(file, FileStructs.MAX_BYTES)))
                .toList());
    }

    /** The files' contents, as the actions store them: off the turn of the actions. */
    public List<NewFile> read() throws Exception {
        var out = new ArrayList<NewFile>();
        for (var read : this.reads) {
            byte[] content;
            try {
                content = read.content()
                        .getThrows();
            } catch (ClientFileException failed) {
                throw new ApiException(failed.reason() == ClientFileException.Reason.TOO_LARGE
                        ? FileStructs.Error.TOO_LARGE
                        : FileStructs.Error.NO_FILE,
                        Map.of("name", read.file()
                                .name()));
            }
            out.add(new NewFile(read.file()
                    .name(),
                    read.file()
                            .type(),
                    content));
        }
        return List.copyOf(out);
    }
}
