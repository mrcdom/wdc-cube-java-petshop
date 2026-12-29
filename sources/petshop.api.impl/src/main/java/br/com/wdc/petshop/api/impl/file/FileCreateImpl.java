package br.com.wdc.petshop.api.impl.file;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.file.FileCreate;
import br.com.wdc.petshop.api.file.FileStructs;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;

/** Stores files of the accepted types, for any member of the staff. */
public final class FileCreateImpl implements ApiCall<FileCreate, List<FileSummary>> {

    private final ApiContext context;

    FileCreateImpl(ApiContext context) {
        this.context = context;
    }

    @Override
    public List<FileSummary> run(FileCreate action) {
        this.context.requireUser();
        return AuxFileStorage.store(action.files(), FileStructs.TYPES, this.context)
                .stream()
                .map(AuxFileStorage::summaryOf)
                .toList();
    }
}
