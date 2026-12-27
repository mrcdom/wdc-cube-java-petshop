package br.com.wdc.petshop.presentation.presenter.restricted.petrecord;

import br.com.wdc.petshop.api.pet.PetStructs.PetRow;

/** Who hosts the pet record and wants to know when a pet is saved: the customer record, to reload its pets. */
public interface PetRecordHost {

    /** A pet was registered or changed, from inside an action of the record. */
    void petSaved(PetRow pet);
}
