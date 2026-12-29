package br.com.wdc.petshop.api.pet;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import io.swagger.v3.oas.annotations.media.Schema;

/** The species, by name in the request's language, with their breed and pet counts. */
public final class SpeciesQuery implements ApiAction<SpeciesQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param species the species
     * @param timing  how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<SpeciesRow> species, ApiTiming timing) {
    }

    /**
     * A species, with its breed and pet counts
     *
     * @param id         the species (dog, cat...)
     * @param name       its name, in the request's language
     * @param breedCount how many breeds it has
     * @param petCount   how many pets it has
     */
    @Schema(description = "A species, with its breed and pet counts")
    @JsonRecord
    public record SpeciesRow(
            @Schema(description = "The species (dog, cat...)") String id,
            @Schema(description = "Its name, in the request's language") String name,
            @Schema(description = "How many breeds it has") Integer breedCount,
            @Schema(description = "How many pets it has") Integer petCount) {

        public static final JsonCodec<SpeciesRow> CODEC = SpeciesQuerySpeciesRowCodec.INSTANCE;
    }

    /** {@code GET /species}. */
    public static final class Contract extends ActionContract<SpeciesQuery, List<SpeciesRow>, Outcome> {

        private Contract() {
            super(HttpMethod.GET, "/species", "pet",
                    "The species",
                    ActionAnswer.listOf(SpeciesRow.CODEC, SpeciesRow.class));
        }

        @Override
        protected void write(ActionRequest request, SpeciesQuery action) {
            // the action has no parameters
        }

        @Override
        protected SpeciesQuery read(ActionRequest request) {
            return new SpeciesQuery();
        }

        @Override
        protected Outcome outcome(ApiReply<List<SpeciesRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
