package br.com.wdc.petshop.presentation.presenter.restricted.petrecord;

import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.presentation.Coded;

/**
 * What each place the pet record is mounted at gives it ({@code pets-detail}, {@code customers-pet}): its keys
 * implement this. The two are never on one path, so both publish the same parameters without two owners.
 */
public interface PetRecordKeys {

    /** The pet; {@code null}: the registration of a new one. */
    Long petId();

    PetRecordKeys withPetId(Long petId);

    /** The tab on show; the first when the address names none. */
    PetTab recordTab();

    PetRecordKeys withRecordTab(PetTab tab);

    /** The pet's row whoever opened the record had, so the header shows before the pet comes. */
    PetRow pet();

    PetRecordKeys withPet(PetRow pet);

    /** Shows the record where the level above offers. */
    void showInParent(Scope scope);

    /** A tab of the address; the first when it names none. */
    static PetTab tabOf(String text) {
        return Coded.of(PetTab.class, text, PetTab.SUMMARY);
    }

    /** What the address writes for {@code tab}: nothing for the first. */
    static String tabInAddress(PetTab tab) {
        return Coded.inAddress(tab, PetTab.SUMMARY);
    }
}
