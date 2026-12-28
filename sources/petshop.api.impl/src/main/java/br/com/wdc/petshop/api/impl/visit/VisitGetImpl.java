package br.com.wdc.petshop.api.impl.visit;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.visit.VisitGet;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;

/** A visit, with its timeline. */
public final class VisitGetImpl implements ApiImpl<VisitGet, VisitRow> {

    @Override
    public VisitRow run(VisitGet action, ApiContext context) {
        context.requireUser();
        return new AuxVisitLookup(PetshopAmbients.of(context)).row(action.visitId());
    }
}
