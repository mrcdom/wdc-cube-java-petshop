package br.com.wdc.petshop.api.impl.customer;

import java.util.ArrayList;
import java.util.Comparator;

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
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.unit.UnitRepository;
import br.com.wdc.petshop.i18n.Collation;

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
        var pv = ProjectionValues.INSTANCE;
        var collator = Collation.of(context.language());
        var units = UnitRepository.BEAN.get()
                .fetch(new UnitCriteria().withProjection(new Unit().withId(pv.i64)
                        .withName(pv.str)))
                .stream()
                .sorted(Comparator.comparing(Unit::name, collator)
                        .thenComparing(Unit::id))
                .toList();
        var situations = CustomerSituation.values();
        // the total, each situation's (the unit kept) and each unit's (the situation kept), in one query
        var criteria = new ArrayList<CustomerCriteria>();
        criteria.add(AuxCustomerFilters.filters(action.search(), situation, action.unitId()));
        for (var each : situations) {
            criteria.add(AuxCustomerFilters.filters(action.search(), each, action.unitId()));
        }
        for (var unit : units) {
            criteria.add(AuxCustomerFilters.filters(action.search(), situation, unit.id()));
        }
        var counts = customers.countEach(criteria);
        var bySituation = new ArrayList<SituationCount>();
        for (var i = 0; i < situations.length; i++) {
            bySituation.add(new SituationCount(Codes.as(CustomerStructs.CustomerSituation.class, situations[i]), counts
                    .get(1 + i)));
        }
        var byUnit = new ArrayList<UnitCount>();
        for (var i = 0; i < units.size(); i++) {
            var unit = units.get(i);
            byUnit.add(new UnitCount(unit.id(), unit.name(), counts.get(1 + situations.length + i)));
        }
        return new CustomerFacets(counts.get(0), bySituation, byUnit);
    }
}
