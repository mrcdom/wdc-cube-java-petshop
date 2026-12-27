package br.com.wdc.petshop.presentation.presenter.restricted.petrecord;

import java.util.List;

import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;

/**
 * What each place the pet record is mounted at gives it ({@code pets-detail}, {@code customers-pet}): its keys
 * implement this. The two are never on one path, so both publish the same parameters without two owners.
 */
public interface PetRecordKeys {

    /** The record's tabs, in the bar's order: the first is the default, and stays out of the address. */
    List<String> TABS = List.of("summary", "data", "vaccines", "medical_notes", "weight", "pedigree", "photos");

    /** The pet; {@code null}: the registration of a new one. */
    Long petId();

    PetRecordKeys withPetId(Long petId);

    /** One of {@link #TABS}. */
    String recordTab();

    PetRecordKeys withRecordTab(String tab);

    /** The pet's row whoever opened the record had, so the header shows before the pet comes. */
    PetRow pet();

    PetRecordKeys withPet(PetRow pet);

    /** Shows the record where the level above offers. */
    void showInParent(Scope scope);

    /** A tab of the address: one of {@link #TABS}, the first when it is none. */
    static String tabOf(String text) {
        return text != null && TABS.contains(text) ? text : TABS.get(0);
    }
}
