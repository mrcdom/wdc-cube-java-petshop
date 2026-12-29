package br.com.wdc.petshop.api.impl.visit;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.visit.FreeSlotQuery;
import br.com.wdc.petshop.api.visit.OpeningHoursQuery;
import br.com.wdc.petshop.api.visit.VisitCreate;
import br.com.wdc.petshop.api.visit.VisitEventCreate;
import br.com.wdc.petshop.api.visit.VisitGet;
import br.com.wdc.petshop.api.visit.VisitQuery;
import br.com.wdc.petshop.api.visit.VisitUpdate;

/** The implementations of the subject {@code visit}. */
public final class VisitApiImpls {

    private VisitApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(VisitQuery.CONTRACT, VisitQueryImpl::new)
                .register(VisitGet.CONTRACT, VisitGetImpl::new)
                .register(VisitCreate.CONTRACT, VisitCreateImpl::new)
                .register(VisitUpdate.CONTRACT, VisitUpdateImpl::new)
                .register(VisitEventCreate.CONTRACT, VisitEventCreateImpl::new)
                .register(FreeSlotQuery.CONTRACT, FreeSlotQueryImpl::new)
                .register(OpeningHoursQuery.CONTRACT, OpeningHoursQueryImpl::new);
    }
}
