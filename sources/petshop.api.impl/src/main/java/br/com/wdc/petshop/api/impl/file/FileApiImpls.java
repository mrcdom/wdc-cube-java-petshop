package br.com.wdc.petshop.api.impl.file;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.file.FileCreate;
import br.com.wdc.petshop.api.file.FileGet;

/** The implementations of the subject {@code file}. */
public final class FileApiImpls {

    private FileApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(FileCreate.CONTRACT, new FileCreateImpl())
                .register(FileGet.CONTRACT, new FileGetImpl());
    }
}
