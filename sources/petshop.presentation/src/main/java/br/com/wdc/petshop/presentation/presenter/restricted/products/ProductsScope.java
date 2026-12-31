package br.com.wdc.petshop.presentation.presenter.restricted.products;

import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;

/**
 * The section's state, which no view draws (no {@code CLASS_ID}): in a prop, so a failed navigation gives it back
 * (framework ADR 0037). The list draws it.
 */
public class ProductsScope extends Scope {

    public final Prop<ProductsWhere> where = prop("where", ProductsWhere.NONE);
}
