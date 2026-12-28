package br.com.wdc.petshop.api.file;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;

/** A stored file's content. */
public final class FileGet implements ApiAction<FileGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long fileId;

    public FileGet() {
        this(null);
    }

    private FileGet(Long fileId) {
        this.fileId = fileId;
    }

    /** The file. */
    public FileGet withFileId(Long fileId) {
        return new FileGet(fileId);
    }

    public Long fileId() {
        return fileId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param content the bytes
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(byte[] content, ApiTiming timing) {
    }

    /** {@code GET /files/{fileId}}. */
    public static final class Contract extends ActionContract<FileGet, byte[], Outcome> {

        private final ActionParam<Long> fileId = path("fileId", ParamType.LONG, "The file");

        private Contract() {
            super(HttpMethod.GET, "/files/{fileId}", "file",
                    "A stored file's content",
                    ActionAnswer.bytes(),
                    FileStructs.Error.FILE_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, FileGet action) {
            request.set(this.fileId, action.fileId());
        }

        @Override
        protected FileGet read(ActionRequest request) {
            return new FileGet()
                    .withFileId(request.get(this.fileId));
        }

        @Override
        protected Outcome outcome(ApiReply<byte[]> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
