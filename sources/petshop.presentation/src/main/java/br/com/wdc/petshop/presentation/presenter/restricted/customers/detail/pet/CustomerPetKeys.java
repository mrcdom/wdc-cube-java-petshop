package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.pet;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetTab;

/** The pet record inside the customer's record, in place of its tabs. */
public class CustomerPetKeys extends CustomerDetailKeys implements PetRecordKeys {

    public static final String PREFIX = "cp";

    public static final CubePlace PLACE = CustomerDetailKeys.PLACE.child("customers-pet",
            CustomerPetPresenter::new);

    private static final class P {
        static final String PET = PREFIX + "-pet";
        static final String TAB = PREFIX + "-tab";
    }

    private static final class A {
        static final String ROW = PREFIX + "-row";
    }

    public CustomerPetKeys(PetshopApplication app) {
        this(app, null);
    }

    public CustomerPetKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    @Override
    public Long petId() {
        var id = intent().getParameterAsLong(P.PET, null);
        return id != null && id > 0 ? id : null;
    }

    @Override
    public CustomerPetKeys withPetId(Long petId) {
        intent().setParameter(P.PET, petId);
        return this;
    }

    @Override
    public PetTab recordTab() {
        return intent().getParameterAsEnum(P.TAB, PetTab.class, PetTab.SUMMARY);
    }

    @Override
    public CustomerPetKeys withRecordTab(PetTab tab) {
        intent().setParameter(P.TAB, tab == PetTab.SUMMARY ? null : tab);
        return this;
    }

    @Override
    public PetRow pet() {
        return (PetRow) intent().getAttribute(A.ROW);
    }

    @Override
    public CustomerPetKeys withPet(PetRow pet) {
        intent().setAttribute(A.ROW, pet);
        return this;
    }
}
