package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.util.Objects;

import br.com.wdc.framework.cube.Download;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.pet.PetStructs.Sex;

/** The pet record's Summary tab: the pet at a glance and its next vaccine. */
public class PetSummaryTabScope extends Scope {

    public static final String CLASS_ID = "61d8a4c3f2b7";

    /** The pet; {@code null} until it comes. */
    public final Prop<Facts> pet = prop("pet");

    /** How the vaccines stand. */
    public final Prop<VaccineSummary> vaccines = prop("vaccines", VaccineSummary.LOADING);

    /** The next dose's vaccine, when {@link #vaccines} is {@code NEXT}. */
    public final Prop<String> nextVaccine = prop("nextVaccine");

    /** The next dose's day, {@code YYYY-MM-DD}. */
    public final Prop<String> nextDate = prop("nextDate");

    /** The next dose is past. */
    public final Prop<Boolean> overdue = prop("overdue", false);

    /** How a pet's vaccines stand, as the summary says it. */
    public enum VaccineSummary {

        /** On their way. */
        LOADING,

        /** They did not come. */
        FAILED,

        /** None recorded. */
        NONE,

        /** Recorded, none to come. */
        NO_PENDING,

        /** A dose to come: the next one's vaccine and day. */
        NEXT;
    }

    /** The pet as the summary shows it: the view words the codes, the age and the weight. */
    public static final class Facts {

        public String name;

        public String speciesName;

        /** Empty when none. */
        public String breedName;

        public AnimalSize size;

        public Sex sex;

        public Boolean neutered;

        /** {@code YYYY-MM-DD}; {@code null} when unknown. */
        public String birth;

        public String coat;

        public String allergies;

        public String customerName;

        /** The last weighing's grams; {@code null} when never weighed. */
        public Integer weightGrams;

        /** The last weighing's day. */
        public String weightDate;

        public Download picture;

        public Facts() {
            // a row the presenter fills field by field
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Facts that && Objects.equals(this.name, that.name) && Objects.equals(
                    this.speciesName, that.speciesName) && Objects.equals(this.breedName, that.breedName)
                    && Objects
                            .equals(this.size, that.size)
                    && Objects.equals(this.sex, that.sex) && Objects.equals(
                            this.neutered, that.neutered)
                    && Objects.equals(this.birth, that.birth) && Objects
                            .equals(this.coat, that.coat)
                    && Objects.equals(this.allergies,
                            that.allergies)
                    && Objects.equals(this.customerName,
                            that.customerName)
                    && Objects.equals(this.weightGrams,
                            that.weightGrams)
                    && Objects.equals(
                            this.weightDate, that.weightDate)
                    && this.picture == that.picture;
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.name, this.breedName, this.birth, this.weightGrams);
        }
    }
}
