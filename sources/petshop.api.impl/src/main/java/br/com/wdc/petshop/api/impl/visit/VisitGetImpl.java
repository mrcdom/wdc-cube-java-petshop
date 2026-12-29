package br.com.wdc.petshop.api.impl.visit;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.visit.VisitGet;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;

/** A visit, with its timeline. */
public final class VisitGetImpl implements ApiCall<VisitGet, VisitRow> {

    private final ApiContext context;

    private final Repos repos;

    VisitGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public VisitRow run(VisitGet action) {
        this.context.requireUser();
        return new AuxVisitLookup(this.repos).row(action.visitId());
    }
}
