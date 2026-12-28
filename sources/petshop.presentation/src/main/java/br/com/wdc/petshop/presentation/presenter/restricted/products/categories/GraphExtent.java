package br.com.wdc.petshop.presentation.presenter.restricted.products.categories;

import br.com.wdc.petshop.presentation.Coded;

/** What the categories' graph draws; the first, the default, stays out of the address. */
public enum GraphExtent implements Coded {

    /** The focus, its parents and its children. */
    BRANCH("branch"),

    /** Every category. */
    ALL("all");

    private final String code;

    GraphExtent(String code) {
        this.code = code;
    }

    @Override
    public String code() {
        return this.code;
    }
}
