package br.com.wdc.petshop.presentation.presenter.restricted.petrecord;

import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;

/**
 * A tab of the pet record: a child of the record, made the first time it is shown and kept while the pet stays. Which
 * tab is on show is the record's parameter; the tabs have none of their own.
 */
public interface PetRecordTab {

    /** What the tab draws. */
    Scope scope();

    /** The tab is shown, by a trip or a click; {@code created}: for the first time. */
    void enter(boolean created);

    /** The pet came, or changed. */
    void showPet(PetRow pet);
}
