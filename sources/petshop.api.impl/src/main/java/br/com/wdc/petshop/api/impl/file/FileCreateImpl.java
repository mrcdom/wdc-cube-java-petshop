package br.com.wdc.petshop.api.impl.file;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.file.FileCreate;
import br.com.wdc.petshop.api.file.FileStructs;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;

/** Stores files of the accepted types, for any member of the staff. */
public final class FileCreateImpl implements ApiImpl<FileCreate, List<FileSummary>> {

    @Override
    public List<FileSummary> run(FileCreate action, ApiContext context) {
        context.requireUser();
        return AuxFileStorage.store(action.files(), FileStructs.TYPES, context)
                .stream()
                .map(AuxFileStorage::summaryOf)
                .toList();
    }
}
