package br.com.wdc.petshop.api.impl.customer;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Locale;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.customer.CustomerFacetsGet.CustomerFacets;
import br.com.wdc.petshop.api.customer.CustomerFacetsGet.SituationCount;
import br.com.wdc.petshop.api.customer.CustomerFacetsGet.UnitCount;
import br.com.wdc.petshop.api.customer.CustomerFacetsGet;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.unit.UnitRepository;

/**
 * The counts of the customer list's panel: the total under every filter; each situation's under the other filters;
 * each unit's, every unit by name, under the other filters.
 */
public final class CustomerFacetsGetImpl implements ApiImpl<CustomerFacetsGet, CustomerFacets> {

    @Override
    public CustomerFacets run(CustomerFacetsGet action, ApiContext context) {
        context.requireUser();
        var customers = CustomerRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var situation = AuxCustomerFilters.situationOf(action.situation());
        var total = customers.count(AuxCustomerFilters.filters(action.search(), situation, action.unitId()));
        var situations = new ArrayList<SituationCount>();
        for (var each : CustomerSituation.values()) {
            situations.add(
                    new SituationCount(Codes.as(CustomerStructs.CustomerSituation.class, each), customers.count(AuxCustomerFilters.filters(action.search(), each,
                            action.unitId()))));
        }
        var pv = ProjectionValues.INSTANCE;
        var collator = Collator.getInstance(Locale.forLanguageTag(context.language()));
        var units = UnitRepository.BEAN.get()
                .fetch(new UnitCriteria().withProjection(new Unit().withId(pv.i64)
                        .withName(pv.str)), 0, 1000)
                .stream()
                .sorted(Comparator.comparing(Unit::name, collator)
                        .thenComparing(Unit::id))
                .map(unit -> new UnitCount(unit.id(), unit.name(), customers.count(AuxCustomerFilters.filters(action
                        .search(), situation, unit.id()))))
                .toList();
        return new CustomerFacets(total, situations, units);
    }
}
