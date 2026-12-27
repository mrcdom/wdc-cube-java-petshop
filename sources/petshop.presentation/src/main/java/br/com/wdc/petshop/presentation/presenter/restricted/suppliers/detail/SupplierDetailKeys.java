package br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.SuppliersKeys;

/** A supplier's record: the supplier; none, the registration of a new one. */
public class SupplierDetailKeys extends SuppliersKeys {

    public static final String PREFIX = "ff";

    public static final CubePlace PLACE = SuppliersKeys.PLACE.child("suppliers-detail", SupplierDetailPresenter::new);

    private static final class P {
        static final String SUPPLIER = PREFIX + "-supplier";
    }

    private static final class A {
        /** The record, which its order dialog tells of a saved order. */
        static final String DETAIL = PREFIX + "-detail";
    }

    public SupplierDetailKeys(PetshopApplication app) {
        this(app, null);
    }

    public SupplierDetailKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected SupplierDetailKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** A positive supplier id; {@code null}: a new supplier. */
    public Long supplier() {
        var id = intent().getParameterAsLong(P.SUPPLIER, null);
        return id != null && id > 0 ? id : null;
    }

    public SupplierDetailKeys withSupplier(Long supplier) {
        intent().setParameter(P.SUPPLIER, supplier);
        return this;
    }

    /** The record, for its order dialog. */
    public SupplierDetailPresenter detail() {
        return (SupplierDetailPresenter) intent().getAttribute(A.DETAIL);
    }

    public SupplierDetailKeys withDetail(SupplierDetailPresenter detail) {
        intent().setAttribute(A.DETAIL, detail);
        return this;
    }
}
