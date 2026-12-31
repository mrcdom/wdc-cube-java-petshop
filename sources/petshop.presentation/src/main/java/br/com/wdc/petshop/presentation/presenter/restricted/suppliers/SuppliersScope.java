package br.com.wdc.petshop.presentation.presenter.restricted.suppliers;

import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;

/**
 * The section's state, which no view draws (no {@code CLASS_ID}): in props, so a failed navigation gives it back
 * (framework ADR 0037). The list draws it.
 */
public class SuppliersScope extends Scope {

    public final Prop<String> search = prop("search");

    public final Prop<Integer> page = prop("page", 1);
}
