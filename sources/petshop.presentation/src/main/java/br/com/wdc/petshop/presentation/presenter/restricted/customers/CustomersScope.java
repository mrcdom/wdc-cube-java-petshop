package br.com.wdc.petshop.presentation.presenter.restricted.customers;

import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSituation;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSort;

/**
 * The section's state, which no view draws (no {@code CLASS_ID}): in props, so a failed navigation gives it back
 * (framework ADR 0037). The list draws it.
 */
public class CustomersScope extends Scope {

    public final Prop<String> search = prop();

    public final Prop<CustomerSituation> situation = prop();

    public final Prop<Long> unit = prop();

    public final Prop<Integer> page = prop(1);

    public final Prop<List<SortTerm<CustomerSort>>> sort = prop(List.of());
}
