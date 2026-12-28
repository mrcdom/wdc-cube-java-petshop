package br.com.wdc.petshop.presentation.presenter.restricted.pets.detail;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetTab;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.PetsKeys;

/** The pet record in the pets section, beside the list. */
public class PetDetailKeys extends PetsKeys implements PetRecordKeys {

    public static final String PREFIX = "pf";

    public static final CubePlace PLACE = PetsKeys.PLACE.child("pets-detail", PetDetailPresenter::new);

    private static final class P {
        static final String PET = PREFIX + "-pet";
        static final String TAB = PREFIX + "-tab";
    }

    private static final class A {
        static final String ROW = PREFIX + "-row";
    }

    public PetDetailKeys(PetshopApplication app) {
        this(app, null);
    }

    public PetDetailKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    @Override
    public Long petId() {
        var id = intent().getParameterAsLong(P.PET, null);
        return id != null && id > 0 ? id : null;
    }

    @Override
    public PetDetailKeys withPetId(Long petId) {
        intent().setParameter(P.PET, petId);
        return this;
    }

    @Override
    public PetTab recordTab() {
        return intent().getParameterAsEnum(P.TAB, PetTab.class, PetTab.SUMMARY);
    }

    @Override
    public PetDetailKeys withRecordTab(PetTab tab) {
        intent().setParameter(P.TAB, tab == PetTab.SUMMARY ? null : tab);
        return this;
    }

    @Override
    public PetRow pet() {
        return (PetRow) intent().getAttribute(A.ROW);
    }

    @Override
    public PetDetailKeys withPet(PetRow pet) {
        intent().setAttribute(A.ROW, pet);
        return this;
    }
}
