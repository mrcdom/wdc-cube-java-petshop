package br.com.wdc.petshop.presentation.presenter.restricted.petrecord;

import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.cube.Download;
import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetStructs.Sex;
import br.com.wdc.petshop.i18n.Message;

/**
 * A pet's record ({@link PetRecordPresenter}), wherever it is mounted: the header, the tabs, and the tab on show, whose
 * scope its own presenter fills. Without a pet, the registration of a new one, on its Data tab alone.
 */
public class PetRecordScope extends Scope {

    public static final String CLASS_ID = "4f9c2e7b1a05";

    /** Where the user came from ("Pets", "Owner record"). */
    public final Prop<Message> origin = prop("origin");

    /** The pet of the address; {@code null}: a new registration. */
    public final Prop<Long> petId = prop("petId");

    /** The header; {@code null} until the pet comes, or on a new registration. */
    public final Prop<Header> header = prop("header");

    /** The customer's record can be opened from here (the pets section's mount). */
    public final Prop<Boolean> canOpenCustomer = prop("canOpenCustomer", false);

    public final Prop<Boolean> loading = prop("loading", false);

    public final ErrorProp<Message> error = errorProp("error");

    /** The tab on show. */
    public final Prop<PetTab> recordTab = prop("recordTab", PetTab.SUMMARY);

    /** The scope of the tab on show. */
    public final Prop<Scope> tabBody = prop("tabBody");

    /** The live tabs, by name: control state, which does not go to the view; replaced, never changed in place. */
    public final transient Prop<Map<PetTab, PetRecordTab>> tabs = prop("tabs", Map.of());

    /** The pet at hand, as the actions answered it. */
    public final transient Prop<PetRow> row = prop("row");

    /** Which pet the record is of ({@code 0}: a new registration); {@code null} before the first trip. */
    public final transient Prop<Long> shownFor = prop("shownFor");

    /** The customer a new pet is registered for, fixed by the mount (the customer record); {@code null}: chosen. */
    public final transient Prop<Long> fixedCustomer = prop("fixedCustomer");

    /** Who wants to know when a pet is saved. */
    public final transient Prop<PetRecordHost> host = prop("host");

    /** Shows another tab: the same place, the same history entry. */
    public final EventOf<PetTab> onSelectTab = eventOf(1, FormParam.asEnum("p.tab", PetTab.class));

    /** Back to where the record was opened from. */
    public final Event onBack = event(2);

    /** Opens the pet's customer's record. */
    public final Event onOpenCustomer = event(3);

    public final Event onRetry = event(4);

    /** The record's header: the view words the codes and the age. */
    public static final class Header {

        public Long id;

        public String name;

        public String speciesId;

        public String speciesName;

        /** Empty when none. */
        public String breedName;

        /** M or F. */
        public Sex sex;

        /** S, M, L or XL. */
        public AnimalSize size;

        /** {@code YYYY-MM-DD}; {@code null} when unknown. */
        public String birth;

        public Boolean neutered;

        public Long customerId;

        public String customerName;

        /** Its main photo, or its drawn portrait. */
        public Download picture;

        public Header() {
            // a row the presenter fills field by field
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Header that && Objects.equals(this.id, that.id) && Objects.equals(this.name,
                    that.name) && Objects.equals(this.speciesId, that.speciesId)
                    && Objects.equals(this.speciesName,
                            that.speciesName)
                    && Objects.equals(this.breedName, that.breedName) && Objects.equals(
                            this.sex, that.sex)
                    && Objects.equals(this.size, that.size) && Objects.equals(
                            this.birth, that.birth)
                    && Objects.equals(this.neutered, that.neutered)
                    && Objects.equals(this.customerId, that.customerId) && Objects.equals(this.customerName,
                            that.customerName)
                    && this.picture == that.picture;
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.speciesId, this.breedName, this.sex, this.size, this.birth,
                    this.customerId);
        }
    }
}
