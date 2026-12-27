package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/** The record's Pets tab: the customer's pets as cards, by name. */
public class CustomerPetsTabScope extends Scope {

    public static final String CLASS_ID = "2d8f6b1a9e53";

    public final Prop<List<PetCard>> pets = prop(List.of());

    public final Prop<Boolean> loading = prop(false);

    public final ErrorProp<Message> error = errorProp();

    public final Event onRetry = event(1);

    /** A pet of the customer. */
    public static final class PetCard {

        public Long id;

        public String name;

        /** The species' id (dog, cat...). */
        public String speciesId;

        public String speciesName;

        /** Empty when none. */
        public String breedName;

        /** M or F. */
        public String sex;

        /** S, M, L or XL. */
        public String size;

        /** {@code YYYY-MM-DD}; {@code null} when unknown. */
        public String birth;

        public Boolean neutered;

        public PetCard() {
        }

        public PetCard(Long id, String name, String speciesId, String speciesName, String breedName, String sex,
                String size, String birth, Boolean neutered) {
            this.id = id;
            this.name = name;
            this.speciesId = speciesId;
            this.speciesName = speciesName;
            this.breedName = breedName;
            this.sex = sex;
            this.size = size;
            this.birth = birth;
            this.neutered = neutered;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof PetCard that && Objects.equals(this.id, that.id) && Objects.equals(this.name,
                    that.name) && Objects.equals(this.speciesId, that.speciesId) && Objects.equals(this.speciesName,
                            that.speciesName) && Objects.equals(this.breedName, that.breedName) && Objects.equals(
                                    this.sex, that.sex) && Objects.equals(this.size, that.size) && Objects.equals(
                                            this.birth, that.birth) && Objects.equals(this.neutered, that.neutered);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.speciesId, this.speciesName, this.breedName, this.sex,
                    this.size, this.birth, this.neutered);
        }
    }
}
