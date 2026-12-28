package br.com.wdc.petshop.api.file;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.file.FileStructs.NewFile;
import br.com.wdc.petshop.api.file.FileStructs.Uploads;

/** Stores files (an attachment of a medical note): each of an accepted type and of at most 5 MB. */
public final class FileCreate implements ApiAction<FileCreate.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final List<NewFile> files;

    public FileCreate() {
        this(null);
    }

    private FileCreate(List<NewFile> files) {
        this.files = files;
    }

    /** The files. */
    public FileCreate withFiles(List<NewFile> files) {
        return new FileCreate(files);
    }

    public List<NewFile> files() {
        return files;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param files the files stored, in the order sent
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<FileSummary> files, ApiTiming timing) {
    }

    /** {@code POST /files}. */
    public static final class Contract extends ActionContract<FileCreate, List<FileSummary>, Outcome> {

        private final ActionBody<Uploads> files = body(Uploads.CODEC, Uploads.class,
                "The files");

        private Contract() {
            super(HttpMethod.POST, "/files", "file",
                    "Stores files",
                    ActionAnswer.listOf(FileSummary.CODEC, FileSummary.class),
                    FileStructs.Error.NO_FILE,
                    FileStructs.Error.BAD_TYPE,
                    FileStructs.Error.TOO_LARGE);
        }

        @Override
        protected void write(ActionRequest request, FileCreate action) {
            request.setBody(this.files, new Uploads(action.files()));
        }

        @Override
        protected FileCreate read(ActionRequest request) {
            return new FileCreate()
                    .withFiles(request.body(this.files)
                            .files());
        }

        @Override
        protected Outcome outcome(ApiReply<List<FileSummary>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
