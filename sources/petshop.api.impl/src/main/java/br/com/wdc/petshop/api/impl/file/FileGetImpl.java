package br.com.wdc.petshop.api.impl.file;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.file.FileGet;
import br.com.wdc.petshop.api.file.FileStructs;
import br.com.wdc.petshop.domain.filerecord.FileStore;

/** A stored file's content, for any member of the staff: the photos and attachments are the chain's. */
public final class FileGetImpl implements ApiCall<FileGet, byte[]> {

    private final ApiContext context;

    FileGetImpl(ApiContext context) {
        this.context = context;
    }

    @Override
    public byte[] run(FileGet action) {
        this.context.requireUser();
        var content = action.fileId() == null ? null
                : FileStore.BEAN.get()
                        .get(action.fileId());
        if (content == null) {
            throw new ApiException(FileStructs.Error.FILE_NOT_FOUND);
        }
        return content.data();
    }
}
