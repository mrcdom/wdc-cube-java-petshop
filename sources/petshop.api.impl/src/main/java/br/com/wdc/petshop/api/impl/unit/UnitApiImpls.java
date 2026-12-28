package br.com.wdc.petshop.api.impl.unit;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.unit.UnitGet;
import br.com.wdc.petshop.api.unit.UnitUpdate;

/** The implementations of the subject {@code unit}. */
public final class UnitApiImpls {

    private UnitApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(UnitGet.CONTRACT, new UnitGetImpl())
                .register(UnitUpdate.CONTRACT, new UnitUpdateImpl());
    }
}
